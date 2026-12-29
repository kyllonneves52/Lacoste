package expo.modules.mozussd;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public final class SmsHttpDelivery {
    public static final SmsHttpDelivery INSTANCE = new SmsHttpDelivery();
    private SmsHttpDelivery() {}

    public final SmsHttpResult send(String url, String token, String smsId, byte[] body, int timeoutMs, boolean payment) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(Math.min(timeoutMs, 15000));
            conn.setReadTimeout(timeoutMs);
            conn.setInstanceFollowRedirects(false);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            if (token != null && !token.isEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer " + token);
            }
            if (smsId != null) {
                conn.setRequestProperty("X-Sms-Id", smsId);
                conn.setRequestProperty("Idempotency-Key", smsId);
            }
            conn.setFixedLengthStreamingMode(body.length);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body);
            }
            int code = conn.getResponseCode();
            InputStream stream = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            StringBuilder sb = new StringBuilder();
            if (stream != null) {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        if (sb.length() > 0) sb.append('\n');
                        sb.append(line);
                    }
                }
            }
            String response = sb.toString();
            String status;
            if (code >= 200 && code < 300) status = "SENT";
            else if (code == 408 || code == 429 || code >= 500) status = "RETRY";
            else status = "FAILED";
            String apiMsg = extractMessage(response);
            String detail = status + " HTTP " + code;
            if (apiMsg != null && !apiMsg.isEmpty()) {
                detail = detail + " — " + apiMsg;
            } else if (response != null && !response.isEmpty() && response.length() < 240) {
                detail = detail + " — " + response.replace('\n', ' ').replace('\r', ' ');
            }
            return new SmsHttpResult(status, code, response, detail);
        } catch (Exception e) {
            return new SmsHttpResult("UNCERTAIN", null, "", "Falha rede: " + e.getClass().getSimpleName());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String extractMessage(String response) {
        if (response == null) return "";
        try {
            String key = "\"message\"";
            int m = response.indexOf(key);
            if (m < 0) return "";
            int c = response.indexOf(':', m + key.length());
            if (c < 0) return "";
            int q1 = response.indexOf('"', c + 1);
            if (q1 < 0) return "";
            int q2 = response.indexOf('"', q1 + 1);
            if (q2 < 0) return "";
            return response.substring(q1 + 1, q2);
        } catch (Exception e) {
            return "";
        }
    }
}
