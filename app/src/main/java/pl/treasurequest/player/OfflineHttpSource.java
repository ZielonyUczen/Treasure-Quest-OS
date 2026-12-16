package pl.treasurequest.player;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
import java.util.concurrent.atomic.AtomicBoolean;

/** HTTPS pobieranie plików pakietu; tylko https, bez przekierowań, z limitem czasu. */
final class OfflineHttpSource implements OfflinePackageSource {
    private final String baseUrl;
    private final String userAgent;
    private final AtomicBoolean cancelled;

    OfflineHttpSource(String baseUrl, String userAgent, AtomicBoolean cancelled) {
        if (baseUrl == null || !baseUrl.startsWith("https://"))
            throw new IllegalArgumentException("Adres pakietu musi być https");
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.userAgent = userAgent == null || userAgent.isEmpty() ? "TreasureQuestOS/offline" : userAgent;
        this.cancelled = cancelled == null ? new AtomicBoolean(false) : cancelled;
    }

    @Override
    public InputStream open(String path) throws IOException {
        if (cancelled.get()) throw new IOException("Anulowano");
        if (path == null || path.isEmpty() || path.startsWith("/") || path.contains(".."))
            throw new IOException("Nieprawidłowa ścieżka pakietu");
        URL url = new URL(baseUrl + "/" + path);
        HttpsURLConnection con = (HttpsURLConnection) url.openConnection();
        con.setConnectTimeout(15000);
        con.setReadTimeout(30000);
        con.setInstanceFollowRedirects(false);
        con.setRequestProperty("User-Agent", userAgent);
        con.setRequestProperty("Accept", "application/json");
        try {
            int code = con.getResponseCode();
            if (code != 200) {
                con.disconnect();
                throw new IOException("HTTP " + code);
            }
            return new FilterInputStream(con.getInputStream()) {
                @Override
                public void close() throws IOException {
                    try {
                        super.close();
                    } finally {
                        con.disconnect();
                    }
                }
            };
        } catch (IOException e) {
            con.disconnect();
            throw e;
        }
    }
}