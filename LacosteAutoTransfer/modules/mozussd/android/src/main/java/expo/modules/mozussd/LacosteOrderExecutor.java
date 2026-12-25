package expo.modules.mozussd;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Executor de pedidos remotos (API PostgreSQL).
 * Implementação Java para garantir presença no APK (evita ClassNotFoundException
 * quando o source set Kotlin não entra no build).
 */
public final class LacosteOrderExecutor {
    public static final LacosteOrderExecutor INSTANCE = new LacosteOrderExecutor();

    private static final String PREFS = "clientes_mb_agent";
    private static final String WORK = "clientesmb.work";
    private final AtomicBoolean busy = new AtomicBoolean(false);

    private LacosteOrderExecutor() {}

    private SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public boolean running(Context c) {
        return prefs(c).getBoolean("running", false);
    }

    public boolean hasWork(Context c) {
        SharedPreferences p = prefs(c);
        String raw = p.getString(WORK, null);
        if (raw == null) {
            boolean flag = p.getBoolean("hasWork", false);
            if (flag) {
                p.edit().putString("lastError",
                        "Existe uma tarefa marcada como ativa, mas o registo local não está disponível.").apply();
            }
            return flag;
        }
        try {
            String phase = new JSONObject(raw).optString("phase");
            boolean active = phase.length() > 0
                    && !"DONE".equals(phase)
                    && !"FAILED".equals(phase)
                    && !"CANCELLED".equals(phase);
            if (!active) p.edit().putBoolean("hasWork", false).apply();
            return active;
        } catch (Exception e) {
            p.edit().putBoolean("hasWork", true)
                    .putString("lastError", "Estado local da tarefa inválido. Fila bloqueada por segurança.").apply();
            return true;
        }
    }

    public boolean ownsSession(Context c, String remoteJobId) {
        if (remoteJobId == null || remoteJobId.isEmpty()) return false;
        return remoteJobId.equals(prefs(c).getString("ownerJobId", ""));
    }

    public void pause(Context c) {
        prefs(c).edit().putBoolean("running", false).apply();
    }

    public void resume(Context c) {
        prefs(c).edit().putBoolean("running", true).apply();
        try {
            UssdRemoteAgent.INSTANCE.attach(c.getApplicationContext(), "order-executor-resume");
        } catch (Throwable ignored) {}
    }

    public Map<String, Object> status(Context c) {
        JSONObject w = current(c);
        Map<String, Object> m = new HashMap<>();
        m.put("executor", "LacosteOrderExecutor");
        m.put("available", true);
        m.put("running", running(c));
        m.put("hasWork", hasWork(c));
        m.put("jobId", w.optString("jobId", ""));
        m.put("phase", w.optString("phase", ""));
        m.put("type", w.optString("type", ""));
        m.put("lastError", prefs(c).getString("lastError", ""));
        m.put("lastActivityAt", prefs(c).getLong("lastActivityAt", 0L));
        return m;
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> history(Context c) {
        List<Map<String, Object>> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs(c).getString("history", "[]"));
            for (int i = 0; i < arr.length() && i < 50; i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                Map<String, Object> row = new HashMap<>();
                Iterator<String> keys = o.keys();
                while (keys.hasNext()) {
                    String k = keys.next();
                    row.put(k, o.opt(k));
                }
                out.add(row);
            }
        } catch (Exception ignored) {}
        return out;
    }

    public JSONObject current(Context c) {
        String w = prefs(c).getString(WORK, null);
        if (w == null) return new JSONObject();
        try { return new JSONObject(w); } catch (Exception e) { return new JSONObject(); }
    }

    /** Main tick: pull pending work and advance phases. */
    public boolean tick(Context c) {
        Context app = c.getApplicationContext();
        if (!busy.compareAndSet(false, true)) return false;
        try {
            Map<String, Object> remote;
            try {
                remote = UssdRemoteAgent.INSTANCE.config(app);
            } catch (Throwable t) {
                remote = new HashMap<>();
            }
            Object enabled = remote.get("enabled");
            boolean remoteOn = enabled instanceof Boolean ? (Boolean) enabled : "true".equals(String.valueOf(enabled));
            if (!remoteOn && !prefs(app).getBoolean("running", false)) return false;

            JSONObject cfg = loadAgentConfig(app);
            if (cfg == null) {
                prefs(app).edit()
                        .putString("lastError", "Configuração incompleta: confirma URL da API, Android ID e token do dispositivo.")
                        .putLong("lastActivityAt", System.currentTimeMillis())
                        .apply();
                return false;
            }

            JSONObject work = current(app);
            if (work.length() > 0) {
                if ("RESULT_PENDING".equals(work.optString("phase"))) {
                    if (System.currentTimeMillis() >= work.optLong("nextAttemptAt", 0L)) {
                        postResult(app, cfg, work);
                    }
                    return true;
                }
                advanceWork(app, cfg, work);
                return true;
            }
            return pullAndStart(app, cfg);
        } catch (Exception e) {
            prefs(app).edit()
                    .putString("lastError", e.getClass().getSimpleName() + ": " + (e.getMessage() != null ? e.getMessage() : "erro"))
                    .putLong("lastActivityAt", System.currentTimeMillis())
                    .apply();
            note(app, "Executor Lacoste: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            return false;
        } finally {
            busy.set(false);
        }
    }

    private String device(Context c) {
        try {
            String id = android.provider.Settings.Secure.getString(
                    c.getContentResolver(), android.provider.Settings.Secure.ANDROID_ID);
            return id != null ? id : "";
        } catch (Exception e) {
            return prefs(c).getString("deviceId", "");
        }
    }

    private JSONObject loadAgentConfig(Context c) {
        try {
            Map<String, Object> remote = UssdRemoteAgent.INSTANCE.config(c);
            String base = String.valueOf(remote.get("baseUrl") != null ? remote.get("baseUrl") : "").replaceAll("/$", "");
            String id = String.valueOf(remote.get("deviceId") != null ? remote.get("deviceId") : "");
            if (id.isEmpty() || "null".equals(id)) id = device(c);
            String token = String.valueOf(remote.get("deviceToken") != null ? remote.get("deviceToken") : "");
            if (token.equals("null")) token = "";
            if (!base.isEmpty() && !token.isEmpty() && !id.isEmpty()) {
                return new JSONObject()
                        .put("apiMode", true)
                        .put("baseUrl", base)
                        .put("deviceId", id)
                        .put("deviceToken", token)
                        .put("pullUrl", base + "/devices/" + id + "/pull")
                        .put("resultUrl", base + "/devices/" + id + "/result");
            }
            String pull = remote.get("pullUrl") != null ? String.valueOf(remote.get("pullUrl")) : "";
            String result = remote.get("resultUrl") != null ? String.valueOf(remote.get("resultUrl")) : "";
            if ((pull == null || pull.isEmpty()) && (result == null || result.isEmpty())) {
                String saved = prefs(c).getString("config", null);
                if (saved == null) return null;
                return new JSONObject(saved);
            }
            return new JSONObject().put("pullUrl", pull != null ? pull : "").put("resultUrl", result != null ? result : "");
        } catch (Exception e) {
            return null;
        }
    }

    private boolean pullAndStart(Context c, JSONObject cfg) {
        try {
            String claimId = device(c);
            boolean ready = !UssdSession.INSTANCE.active() && !hasWork(c);
            if (!cfg.optBoolean("apiMode")) return false;
            if (!ready) return false;

            JSONObject resp = requestApi(c, cfg, false, null);
            if (resp == null) return false;
            JSONObject job = resp.optJSONObject("job");
            if (job == null) {
                long now = System.currentTimeMillis();
                long last = prefs(c).getLong("lastEmptyPullTraceAt", 0L);
                if (now - last >= 60000L) {
                    prefs(c).edit().putLong("lastEmptyPullTraceAt", now).apply();
                    note(c, "PULL_EMPTY: fila sem pedidos");
                }
                return false;
            }

            JSONArray arr = job.optJSONArray("steps");
            if (arr == null) arr = new JSONArray();
            boolean isStock = "stock".equals(job.optString("type"));
            JSONObject work = new JSONObject()
                    .put("config", cfg)
                    .put("type", job.optString("type", "megas").toLowerCase())
                    .put("stockRepetitions", job.optInt("repetitions"))
                    .put("stockTarget", job.optString("targetValue"))
                    .put("numero", job.optString("numero"))
                    .put("valorMT", job.optString("valorMT"))
                    .put("apiMode", true)
                    .put("jobId", job.optString("jobId"))
                    .put("deviceId", cfg.optString("deviceId", claimId))
                    .put("ussdCode", job.optString("ussdCode"))
                    .put("sim", job.optInt("sim", 1))
                    .put("steps", arr)
                    .put("phase", "TRANSFER_START")
                    .put("startedAt", System.currentTimeMillis())
                    .put("phaseAt", System.currentTimeMillis());

            if (work.optString("jobId").isEmpty()) return false;
            if (!isStock && (work.optString("ussdCode").isEmpty() || arr.length() == 0)) return false;

            prefs(c).edit()
                    .putString(WORK, work.toString())
                    .putBoolean("hasWork", true)
                    .putBoolean("running", true)
                    .putString("ownerJobId", work.optString("jobId"))
                    .putLong("lastActivityAt", System.currentTimeMillis())
                    .apply();
            note(c, "VENDA AUTO: tarefa " + work.optString("jobId") + " reservada");
            advanceWork(c, cfg, work);
            return true;
        } catch (Exception e) {
            prefs(c).edit().putString("lastError", "pull: " + e.getMessage()).apply();
            return false;
        }
    }

    private void advanceWork(Context c, JSONObject cfg, JSONObject work) {
        try {
            String phase = work.optString("phase");
            String type = work.optString("type");
            int sim = work.optInt("sim", 1);
            if (sim < 1 || sim > 2) sim = 1;

            if ("TRANSFER_START".equals(phase)) {
                if (UssdSession.INSTANCE.active()) return;
                try {
                    if ("stock".equals(type)) {
                        UssdSession.INSTANCE.startStock(
                                c,
                                work.optInt("stockRepetitions"),
                                work.optString("stockTarget"),
                                sim,
                                work.optString("jobId")
                        );
                    } else if ("credito".equals(type) || "saldo".equals(type)) {
                        UssdSession.INSTANCE.startCreditTransfer(
                                c,
                                work.optString("valorMT"),
                                work.optString("numero"),
                                sim,
                                work.optString("jobId")
                        );
                    } else {
                        JSONArray steps = work.optJSONArray("steps");
                        if (steps == null) steps = new JSONArray();
                        // start(context, code, slotIndex, steps, transport, jobId, ...)
                        UssdSession.INSTANCE.start(
                                c,
                                work.optString("ussdCode"),
                                sim - 1,
                                stepsToList(steps),
                                "TRANSFER",
                                work.optString("jobId"),
                                true
                        );
                    }
                } catch (Throwable startErr) {
                    work.put("phase", "RESULT_PENDING");
                    work.put("resultPayload", new JSONObject()
                            .put("jobId", work.optString("jobId"))
                            .put("state", "FAILED")
                            .put("simSlot", sim)
                            .put("result", new JSONObject().put("error", startErr.getMessage() != null ? startErr.getMessage() : "Falha ao iniciar USSD")));
                    work.put("nextAttemptAt", System.currentTimeMillis());
                    saveWork(c, work);
                    return;
                }
                work.put("phase", "TRANSFER_RUNNING");
                work.put("phaseAt", System.currentTimeMillis());
                saveWork(c, work);
                // progress
                try {
                    requestApi(c, cfg, true, new JSONObject()
                            .put("jobId", work.optString("jobId"))
                            .put("state", "RUNNING")
                            .put("simSlot", sim)
                            .put("result", new JSONObject().put("phase", "TRANSFER_RUNNING")));
                } catch (Throwable ignored) {}
                return;
            }

            if ("TRANSFER_RUNNING".equals(phase)) {
                if (UssdSession.INSTANCE.active()) return;
                // session finished — collect result
                Map<?, ?> snap;
                try {
                    snap = UssdSession.INSTANCE.snapshot();
                } catch (Throwable t) {
                    snap = new HashMap<>();
                }
                String state = "SUCCESS";
                if (snap != null) {
                    Object st = snap.get("state");
                    if (st != null) state = String.valueOf(st).toUpperCase();
                    if ("FAILED".equals(state) || "UNKNOWN".equals(state) || "CANCELLED".equals(state)) {
                        // keep
                    } else if ("SUCCESS".equals(state) || "COMPLETED".equals(state)) {
                        state = "SUCCESS";
                    } else {
                        state = "UNKNOWN";
                    }
                } else {
                    state = "UNKNOWN";
                }
                JSONObject result = new JSONObject();
                if (snap != null) {
                    for (Map.Entry<?, ?> e : snap.entrySet()) {
                        try { result.put(String.valueOf(e.getKey()), e.getValue()); } catch (Exception ignored) {}
                    }
                }
                result.put("simulated", false);
                JSONObject payload = new JSONObject()
                        .put("jobId", work.optString("jobId"))
                        .put("state", state)
                        .put("simSlot", sim)
                        .put("result", result);
                work.put("resultPayload", payload);
                work.put("phase", "RESULT_PENDING");
                work.put("nextAttemptAt", System.currentTimeMillis());
                saveWork(c, work);
                postResult(c, cfg, work);
            }
        } catch (Exception e) {
            prefs(c).edit().putString("lastError", "advance: " + e.getMessage()).apply();
        }
    }

    private void postResult(Context c, JSONObject cfg, JSONObject work) {
        try {
            JSONObject payload = work.optJSONObject("resultPayload");
            if (payload == null) {
                clearWork(c);
                return;
            }
            JSONObject resp = requestApi(c, cfg, true, payload);
            if (resp != null && (resp.optBoolean("ok") || resp.optBoolean("accepted") || resp.optBoolean("terminal"))) {
                String state = payload.optString("state");
                note(c, "LACOSTE: resultado " + state + " confirmado pela API");
                recordHistory(c, payload);
                clearWork(c);
            } else {
                long attempts = work.optLong("resultAttempts", 0) + 1;
                work.put("resultAttempts", attempts);
                long delay = Math.min(60000L, 3000L * attempts);
                work.put("nextAttemptAt", System.currentTimeMillis() + delay);
                saveWork(c, work);
                note(c, "LACOSTE: API não confirmou o resultado; será reenviado.");
            }
        } catch (Exception e) {
            prefs(c).edit().putString("lastError", "postResult: " + e.getMessage()).apply();
        }
    }

    private void saveWork(Context c, JSONObject work) {
        prefs(c).edit()
                .putString(WORK, work.toString())
                .putBoolean("hasWork", true)
                .putLong("lastActivityAt", System.currentTimeMillis())
                .apply();
    }

    private void clearWork(Context c) {
        prefs(c).edit()
                .remove(WORK)
                .putBoolean("hasWork", false)
                .remove("ownerJobId")
                .putLong("lastActivityAt", System.currentTimeMillis())
                .apply();
    }

    private void recordHistory(Context c, JSONObject payload) {
        try {
            SharedPreferences p = prefs(c);
            JSONArray old;
            try { old = new JSONArray(p.getString("history", "[]")); } catch (Exception e) { old = new JSONArray(); }
            JSONArray next = new JSONArray().put(payload);
            for (int i = 0; i < Math.min(old.length(), 49); i++) next.put(old.getJSONObject(i));
            String failure = "";
            String state = payload.optString("state");
            if ("FAILED".equals(state) || "UNKNOWN".equals(state)) {
                JSONObject result = payload.optJSONObject("result");
                failure = result != null ? result.optString("error", "Resultado não confirmado") : "Resultado não confirmado";
            }
            p.edit().putString("history", next.toString()).putString("lastError", failure)
                    .putLong("lastActivityAt", System.currentTimeMillis()).apply();
        } catch (Exception ignored) {}
    }

    private JSONObject requestApi(Context c, JSONObject cfg, boolean isResult, JSONObject payload) {
        HttpURLConnection conn = null;
        try {
            String url = cfg.optString(isResult ? "resultUrl" : "pullUrl");
            if (url.isEmpty()) return null;
            String token = cfg.optString("deviceToken");
            String deviceId = cfg.optString("deviceId", device(c));

            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(12000);
            conn.setReadTimeout(15000);
            conn.setInstanceFollowRedirects(false);
            conn.setUseCaches(false);
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestProperty("X-Device-ID", deviceId);
            conn.setRequestProperty("X-Android-ID", deviceId);
            conn.setRequestProperty("X-App-Token", token);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setDoOutput(true);

            JSONObject body = payload != null ? payload : new JSONObject().put("ready", true);
            byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
            conn.setFixedLengthStreamingMode(bytes.length);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bytes);
            }

            int code = conn.getResponseCode();
            InputStream stream = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            String text = "";
            if (stream != null) {
                BufferedReader br = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                text = sb.toString();
            }
            JSONObject json;
            try { json = new JSONObject(text.isEmpty() ? "{}" : text); } catch (Exception e) { json = new JSONObject(); }
            json.put("httpStatus", code);
            if (code >= 400) {
                String detail = json.optString("message", json.optString("error", text.length() > 180 ? text.substring(0, 180) : text));
                String message = "API remota HTTP " + code + ": " + (detail.isEmpty() ? "sem detalhe" : detail);
                prefs(c).edit().putString("lastError", message).putLong("lastActivityAt", System.currentTimeMillis()).apply();
                note(c, message);
            }
            return json;
        } catch (Exception e) {
            String message = "API remota " + e.getClass().getSimpleName() + ": " + (e.getMessage() != null ? e.getMessage() : "sem detalhe");
            prefs(c).edit().putString("lastError", message).putLong("lastActivityAt", System.currentTimeMillis()).apply();
            note(c, message);
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }


    private java.util.List<UssdStep> stepsToList(JSONArray arr) {
        java.util.List<UssdStep> list = new java.util.ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            Object o = arr.opt(i);
            if (o instanceof JSONObject) {
                JSONObject jo = (JSONObject) o;
                list.add(new UssdStep(jo.optString("input", jo.optString("send", "")), jo.optString("expect", null)));
            } else {
                list.add(new UssdStep(String.valueOf(o)));
            }
        }
        return list;
    }

    private void note(Context c, String msg) {
        try { SmsSettings.INSTANCE.note(c, msg); } catch (Throwable ignored) {}
        try { android.util.Log.i("LacosteOrderExecutor", msg); } catch (Throwable ignored) {}
    }
}
