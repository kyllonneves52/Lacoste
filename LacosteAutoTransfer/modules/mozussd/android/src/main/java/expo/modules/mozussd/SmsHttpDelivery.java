package expo.modules.mozussd;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import kotlin.Metadata;
import kotlin.Result;
import kotlin.ResultKt;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.io.CloseableKt;
import kotlin.io.ConstantsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.Charsets;

/* compiled from: SmsDeliveryPolicy.kt */
@Metadata(d1 = {"\u00004\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0003\n\u0002\u0010\u0012\n\u0000\n\u0002\u0010\b\n\u0000\n\u0002\u0010\u000b\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J:\u0010\u0004\u001a\u00020\u00052\u0006\u0010\u0006\u001a\u00020\u00072\u0006\u0010\b\u001a\u00020\u00072\u0006\u0010\t\u001a\u00020\u00072\u0006\u0010\n\u001a\u00020\u000b2\b\b\u0002\u0010\f\u001a\u00020\r2\b\b\u0002\u0010\u000e\u001a\u00020\u000fJ\u0014\u0010\u0010\u001a\u00020\u0007*\u00020\u00112\u0006\u0010\u0012\u001a\u00020\rH\u0002¨\u0006\u0013"}, d2 = {"Lexpo/modules/mozussd/SmsHttpDelivery;", "", "<init>", "()V", "send", "Lexpo/modules/mozussd/SmsHttpResult;", "endpoint", "", "token", "eventId", "body", "", "timeoutMs", "", "idempotent", "", "readTextBounded", "Ljava/io/Reader;", "limit", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class SmsHttpDelivery {
    public static final SmsHttpDelivery INSTANCE = new SmsHttpDelivery();

    private SmsHttpDelivery() {
    }

    public static /* synthetic */ SmsHttpResult send$default(SmsHttpDelivery smsHttpDelivery, String str, String str2, String str3, byte[] bArr, int i, boolean z, int i2, Object obj) {
        if ((i2 & 16) != 0) {
            i = 600000;
        }
        int i3 = i;
        if ((i2 & 32) != 0) {
            z = false;
        }
        return smsHttpDelivery.send(str, str2, str3, bArr, i3, z);
    }

    /* JADX WARN: Code restructure failed: missing block: B:28:0x00d8, code lost:
    
        if (r0 != null) goto L33;
     */
    /* JADX WARN: Multi-variable type inference failed */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    public final SmsHttpResult send(String endpoint, String token, String eventId, byte[] body, int timeoutMs, boolean idempotent) {
        HttpURLConnection httpURLConnection;
        boolean z;
        Object m468constructorimpl;
        String str;
        Intrinsics.checkNotNullParameter(endpoint, "endpoint");
        Intrinsics.checkNotNullParameter(token, "token");
        Intrinsics.checkNotNullParameter(eventId, "eventId");
        Intrinsics.checkNotNullParameter(body, "body");
        URL url = new URL(endpoint);
        boolean z2 = false;
        int i = 0;
        Object[] objArr = false;
        while (i < 5) {
            HttpURLConnection httpURLConnection2 = null;
            try {
                try {
                    URLConnection openConnection = url.openConnection();
                    Intrinsics.checkNotNull(openConnection, "null cannot be cast to non-null type java.net.HttpURLConnection");
                    httpURLConnection = (HttpURLConnection) openConnection;
                } catch (Throwable th) {
                    th = th;
                }
                try {
                    try {
                        httpURLConnection.setConnectTimeout(timeoutMs);
                        httpURLConnection.setReadTimeout(30000);
                        httpURLConnection.setInstanceFollowRedirects(z2);
                        httpURLConnection.setRequestMethod("POST");
                        httpURLConnection.setDoOutput(true);
                        httpURLConnection.setFixedLengthStreamingMode(body.length);
                        z = z2;
                        httpURLConnection.setRequestProperty("Authorization", "Bearer " + token);
                        httpURLConnection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                        httpURLConnection.setRequestProperty("Accept", "application/json");
                        httpURLConnection.setRequestProperty("Idempotency-Key", eventId);
                        httpURLConnection.connect();
                    } catch (Exception e) {
                        e = e;
                        httpURLConnection2 = httpURLConnection;
                    }
                    try {
                        OutputStream outputStream = httpURLConnection.getOutputStream();
                        try {
                            outputStream.write(body);
                            Unit unit = Unit.INSTANCE;
                            CloseableKt.closeFinally(outputStream, null);
                            int responseCode = httpURLConnection.getResponseCode();
                            try {
                                Result.Companion companion = Result.INSTANCE;
                                SmsHttpDelivery smsHttpDelivery = this;
                                InputStream errorStream = responseCode >= 400 ? httpURLConnection.getErrorStream() : httpURLConnection.getInputStream();
                                if (errorStream != null) {
                                    InputStreamReader inputStreamReader = new InputStreamReader(errorStream, Charsets.UTF_8);
                                    BufferedReader bufferedReader = inputStreamReader instanceof BufferedReader ? (BufferedReader) inputStreamReader : new BufferedReader(inputStreamReader, ConstantsKt.DEFAULT_BUFFER_SIZE);
                                    try {
                                        str = readTextBounded(bufferedReader, ConstantsKt.DEFAULT_BUFFER_SIZE);
                                        CloseableKt.closeFinally(bufferedReader, null);
                                    } finally {
                                        try {
                                            break;
                                        } finally {
                                        }
                                    }
                                }
                                str = "";
                                m468constructorimpl = Result.m468constructorimpl(str);
                            } catch (Throwable th2) {
                                Result.Companion companion2 = Result.INSTANCE;
                                m468constructorimpl = Result.m468constructorimpl(ResultKt.createFailure(th2));
                            }
                            if (Result.m474isFailureimpl(m468constructorimpl)) {
                                m468constructorimpl = "";
                            }
                            String str2 = (String) m468constructorimpl;
                            Integer[] numArr = new Integer[2];
                            numArr[z ? 1 : 0] = 307;
                            numArr[1] = 308;
                            if (!CollectionsKt.listOf((Object[]) numArr).contains(Integer.valueOf(responseCode))) {
                                SmsHttpResult smsHttpResult = (200 > responseCode || responseCode >= 300) ? (!idempotent || responseCode < 500) ? responseCode >= 500 ? new SmsHttpResult("UNCERTAIN", Integer.valueOf(responseCode), str2, "A API pode já ter recebido o SMS; reenvio automático bloqueado") : new SmsHttpResult("REJECTED", Integer.valueOf(responseCode), str2, "API recusou o envio; HTTP " + responseCode) : new SmsHttpResult("RETRY", Integer.valueOf(responseCode), str2, "Servidor indisponível; o evento autenticado pode ser repetido sem duplicação") : new SmsHttpResult("SENT", Integer.valueOf(responseCode), str2, "API respondeu HTTP " + responseCode + "; consulte a resposta para o resultado do recibo");
                                httpURLConnection.disconnect();
                                return smsHttpResult;
                            }
                            String headerField = httpURLConnection.getHeaderField("Location");
                            if (headerField == null) {
                                SmsHttpResult smsHttpResult2 = new SmsHttpResult("REJECTED", Integer.valueOf(responseCode), str2, "Redirecionamento sem destino");
                                httpURLConnection.disconnect();
                                return smsHttpResult2;
                            }
                            URL url2 = new URL(url, headerField);
                            if (!SmsDeliveryPolicy.INSTANCE.safeRedirect(url, url2)) {
                                SmsHttpResult smsHttpResult3 = new SmsHttpResult("REJECTED", Integer.valueOf(responseCode), "", "Redirecionamento bloqueado para proteger a chave");
                                httpURLConnection.disconnect();
                                return smsHttpResult3;
                            }
                            httpURLConnection.disconnect();
                            i++;
                            z2 = z ? 1 : 0;
                            url = url2;
                            objArr = true;
                        } finally {
                        }
                    } catch (Exception e2) {
                        e = e2;
                        httpURLConnection2 = httpURLConnection;
                        objArr = true;
                        SmsHttpResult smsHttpResult4 = new SmsHttpResult((!objArr == true || idempotent) ? "RETRY" : "UNCERTAIN", null, null, ((!objArr == true || idempotent) ? new StringBuilder().append("Ligação indisponível (").append(e.getClass().getSimpleName()).append(")") : new StringBuilder().append("Sem confirmação após o envio; não será repetido automaticamente (").append(e.getClass().getSimpleName()).append(")")).toString(), 6, null);
                        if (httpURLConnection2 != null) {
                            httpURLConnection2.disconnect();
                        }
                        return smsHttpResult4;
                    }
                } catch (Throwable th3) {
                    th = th3;
                    httpURLConnection2 = httpURLConnection;
                    if (httpURLConnection2 != null) {
                        httpURLConnection2.disconnect();
                    }
                    throw th;
                }
            } catch (Exception e3) {
                e = e3;
            }
        }
        return new SmsHttpResult("REJECTED", null, null, "Demasiados redirecionamentos", 6, null);
    }

    private final String readTextBounded(Reader reader, int i) {
        int read;
        char[] cArr = new char[1024];
        StringBuilder sb = new StringBuilder();
        while (sb.length() < i && (read = reader.read(cArr, 0, Math.min(1024, i - sb.length()))) >= 0) {
            sb.append(cArr, 0, read);
        }
        String sb2 = sb.toString();
        Intrinsics.checkNotNullExpressionValue(sb2, "toString(...)");
        return sb2;
    }
}
