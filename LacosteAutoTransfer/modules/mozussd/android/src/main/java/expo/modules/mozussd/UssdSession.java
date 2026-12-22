package expo.modules.mozussd;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.telephony.TelephonyManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * USSD session engine — rewritten clean from DEX classes3.
 * Coordinates dialing, accessibility popup handling, step sequence and result.
 */
public final class UssdSession {
    public static final UssdSession INSTANCE = new UssdSession();

    public enum State {
        IDLE, RUNNING, MENU_DETECTED, WAITING_CARRIER, COMPLETED, SUCCESS, FAILED, UNKNOWN, CANCELLED
    }

    private final Handler main = new Handler(Looper.getMainLooper());
    private State state = State.IDLE;
    private String code = "";
    private int slot = 0;
    private List<UssdStep> steps = new ArrayList<>();
    private int stepIndex = 0;
    private String transport = "CUSTOM";
    private String jobId = null;
    private boolean requireCarrierFinal = false;
    private String lastContent = "";
    private String error = null;
    private long startedAt = 0L;
    private long finishedAt = 0L;
    private final ClientesMbSessionGuard sessionGuard = ClientesMbSessionGuard.INSTANCE;
    private final UssdFlowGate flowGate = UssdFlowGate.INSTANCE;
    private final UssdCompletionTracker completionTracker = UssdCompletionTracker.INSTANCE;

    private UssdSession() {}

    public final synchronized boolean active() {
        return state == State.RUNNING || state == State.MENU_DETECTED || state == State.WAITING_CARRIER;
    }

    public final synchronized void restoreInterrupted(Context app) {
        try {
            Map<String, Object> saved = UssdStorage.INSTANCE.toMap(
                new org.json.JSONObject(
                    UssdStorage.INSTANCE.prefs(app).getString("session", "{}")
                )
            );
            Object st = saved.get("state");
            if (st != null) {
                String s = String.valueOf(st);
                if ("RUNNING".equals(s) || "MENU_DETECTED".equals(s) || "WAITING_CARRIER".equals(s)) {
                    // mark failed on restore — device rebooted mid-session
                    state = State.FAILED;
                    error = "Sessão interrompida";
                    finishedAt = System.currentTimeMillis();
                    persist(app, true);
                }
            }
        } catch (Exception ignored) {}
    }

    public final synchronized Map<String, Object> start(
            Context app, String requestedCode, int slotIndex, List<UssdStep> requestedSteps,
            String requestedTransport, String remoteJobId, boolean requireCarrierFinal) {
        return start(app, requestedCode, slotIndex, requestedSteps, requestedTransport,
            remoteJobId, requireCarrierFinal, null, null, null);
    }

    public final synchronized Map<String, Object> start(
            Context app, String requestedCode, int slotIndex, List<UssdStep> requestedSteps,
            String requestedTransport, String remoteJobId, boolean requireCarrierFinal,
            String receiptMode, String balanceLabel, String balanceUnit) {
        if (active()) {
            Map<String, Object> rej = new HashMap<>();
            rej.put("state", "FAILED");
            rej.put("error", "Já existe uma sessão activa");
            return rej;
        }
        if (requestedCode == null || requestedCode.trim().isEmpty()) {
            Map<String, Object> rej = new HashMap<>();
            rej.put("state", "FAILED");
            rej.put("error", "Código USSD em falta");
            return rej;
        }
        if (app.checkSelfPermission(android.Manifest.permission.CALL_PHONE)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            Map<String, Object> rej = new HashMap<>();
            rej.put("state", "FAILED");
            rej.put("error", "Sem permissão CALL_PHONE");
            return rej;
        }

        this.code = requestedCode.trim();
        this.slot = Math.max(0, slotIndex);
        this.steps = requestedSteps != null ? new ArrayList<>(requestedSteps) : new ArrayList<>();
        this.stepIndex = 0;
        this.transport = requestedTransport != null ? requestedTransport : "CUSTOM";
        this.jobId = remoteJobId;
        this.requireCarrierFinal = requireCarrierFinal;
        this.lastContent = "";
        this.error = null;
        this.startedAt = System.currentTimeMillis();
        this.finishedAt = 0L;
        this.state = State.RUNNING;
        completionTracker.reset();
        sessionGuard.begin(this.transport, "DIAL");

        persist(app, true);
        dial(app, this.code, this.slot);

        // arm timeout
        main.postDelayed(this::timeoutIfNeeded, ClientesMbTransferPolicy.STEP_TIMEOUT_MS * 3);

        return snapshot();
    }

    private void dial(Context app, String ussdCode, int simSlot) {
        try {
            String encoded = ussdCode.replace("#", Uri.encode("#"));
            Intent intent = new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + encoded));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            // Optional: subscription for dual SIM
            intent.putExtra("com.android.phone.extra.slot", simSlot);
            intent.putExtra("android.telecom.extra.PHONE_ACCOUNT_HANDLE", simSlot);
            app.startActivity(intent);
        } catch (Exception e) {
            synchronized (this) {
                state = State.FAILED;
                error = "Falha ao marcar: " + e.getClass().getSimpleName();
                finishedAt = System.currentTimeMillis();
                persist(app, true);
            }
        }
    }

    public final synchronized void onPopup(UssdPopup current) {
        if (!active() || current == null) return;
        String content = current.getContent();
        if (content != null && !content.isEmpty()) lastContent = content;
        completionTracker.observe(content);

        // Manual MB transfer: validate the operator's real balance before entering the requested amount.
        if ("TRANSFER".equalsIgnoreCase(transport) && stepIndex == 2 && content != null) {
            String normalized = content.toLowerCase(java.util.Locale.ROOT);
            if (normalized.contains("saldo de dados") || normalized.contains("quantos megas")) {
                int available = extractBalanceMb(content);
                int requested = -1;
                try { requested = Integer.parseInt(steps.get(2).getInput().replaceAll("\\D", "")); }
                catch (Exception ignored) {}
                if (available < 0) {
                    finish(State.FAILED, "Não foi possível ler o saldo real de MB apresentado pela operadora. Transferência interrompida.");
                    return;
                }
                if (requested < 0 || available < requested) {
                    finish(State.FAILED, "Saldo insuficiente. Disponível: " + available + " MB; solicitado: " + requested + " MB.");
                    return;
                }
            }
        }

        if (current.getHasInput() && stepIndex < steps.size()) {
            UssdStep step = steps.get(stepIndex);
            UssdAccessibilityService svc = UssdAccessibilityService.instance;
            if (svc != null) {
                String input = step.getInput();
                if (input != null && svc.setInputText(input)) {
                    // try send
                    main.postDelayed(() -> {
                        UssdAccessibilityService s = UssdAccessibilityService.instance;
                        if (s != null) {
                            if (!s.clickByText("Enviar") && !s.clickByText("Send")
                                    && !s.clickByText("OK") && !s.clickByText("ok")) {
                                s.clickByText("enviar");
                            }
                        }
                    }, 300L);
                    stepIndex++;
                    sessionGuard.advance("STEP_" + stepIndex);
                    return;
                }
            }
        }

        // Menu: if steps remain and content looks like menu, send next digit
        if (stepIndex < steps.size() && flowGate.isMenu(content)) {
            UssdStep step = steps.get(stepIndex);
            UssdAccessibilityService svc = UssdAccessibilityService.instance;
            if (svc != null && step.getInput() != null) {
                svc.clickByText(step.getInput());
                stepIndex++;
                return;
            }
        }

        // Carrier final
        CarrierOutcome outcome = UssdCarrierConfirmation.INSTANCE.classify(content);
        if (outcome == CarrierOutcome.SUCCESS) {
            finish(State.SUCCESS, null);
        } else if (outcome == CarrierOutcome.FAILURE) {
            finish(State.FAILED, content);
        } else if (requireCarrierFinal) {
            state = State.WAITING_CARRIER;
        } else if (stepIndex >= steps.size() && !current.getHasInput()) {
            finish(State.COMPLETED, null);
        }
    }

    private int extractBalanceMb(String text) {
        if (text == null) return -1;
        for (String line : text.split("\\n")) {
            String low = line.toLowerCase(java.util.Locale.ROOT);
            if (!low.contains("mb")) continue;
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("([0-9][0-9 .]*)\\s*mb", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(low);
            if (m.find()) {
                try { return Integer.parseInt(m.group(1).replaceAll("[^0-9]", "")); }
                catch (Exception ignored) {}
            }
        }
        return -1;
    }

    public final synchronized Map<String, Object> cancel() {
        return finish(State.CANCELLED, "Cancelado");
    }

    public final synchronized Map<String, Object> finish(State s, String err) {
        if (s != null) state = s;
        if (err != null) error = err;
        finishedAt = System.currentTimeMillis();
        sessionGuard.clear();
        return snapshot();
    }

    private synchronized void timeoutIfNeeded() {
        if (active()) {
            finish(State.FAILED, "Timeout USSD");
        }
    }

    public final synchronized Map<String, Object> snapshot() {
        Map<String, Object> m = new HashMap<>();
        m.put("state", state.name());
        m.put("code", code);
        m.put("slot", slot);
        m.put("stepIndex", stepIndex);
        m.put("stepsTotal", steps.size());
        m.put("transport", transport);
        m.put("jobId", jobId);
        m.put("lastContent", lastContent);
        m.put("error", error);
        m.put("startedAt", startedAt);
        m.put("finishedAt", finishedAt);
        m.put("active", active());
        return m;
    }

    public final synchronized Map<String, Object> diagnostics() {
        Map<String, Object> m = snapshot();
        m.put("service", "UssdSession");
        return m;
    }

    private void persist(Context app, boolean durable) {
        try {
            UssdStorage.INSTANCE.save(app, snapshot(), durable);
        } catch (Exception ignored) {}
    }
}
