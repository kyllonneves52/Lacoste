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
            return new SmsHttpResult(status, code, response, status + " HTTP " + code);
        } catch (Exception e) {
            return new SmsHttpResult("UNCERTAIN", null, "", "Falha rede: " + e.getClass().getSimpleName());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
