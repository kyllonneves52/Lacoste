package expo.modules.mozussd;

public final class SmsHttpResult {
    private final String status;
    private final Integer http;
    private final String response;
    private final String detail;

    public SmsHttpResult(String status, Integer http, String response, String detail) {
        this.status = status;
        this.http = http;
        this.response = response == null ? "" : response;
        this.detail = detail == null ? "" : detail;
    }
    public String getStatus() { return status; }
    public Integer getHttp() { return http; }
    public String getResponse() { return response; }
    public String getDetail() { return detail; }
}
