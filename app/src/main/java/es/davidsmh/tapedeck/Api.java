package es.davidsmh.tapedeck;

import android.webkit.CookieManager;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Cliente minimo de Tapedeck: reutiliza la cookie de sesion (oauth2-proxy) del WebView. */
final class Api {
    static final String HOST = "music-dw.davidsmh.es";
    static final String BASE = "https://" + HOST;
    static final String COOKIE_NAME = "_oauth2_proxy_music_dw";
    static final int OK = 0, AUTH = 1, ERROR = 2;

    private static final Pattern URL_RE = Pattern.compile("https?://[^\\s<>\"]+");

    static boolean hasSession() {
        String c = CookieManager.getInstance().getCookie(BASE);
        return c != null && c.contains(COOKIE_NAME);
    }

    /** Saca la primera URL del texto compartido ("Mira esto https://music.youtube.com/watch?v=..."). */
    static String extractUrl(String text) {
        if (text == null) return null;
        Matcher m = URL_RE.matcher(text);
        while (m.find()) {
            String u = m.group().replaceAll("[)\\].,;]+$", "");
            if (isMediaUrl(u)) return u;
        }
        return null;
    }

    /** Solo enlaces de música admitidos (el servidor aplica la misma lista). Cualquier app puede
     *  mandar texto a «Compartir» o abrir MainActivity: así no se encola nada arbitrario. */
    static boolean isMediaUrl(String url) {
        if (url == null) return false;
        try {
            android.net.Uri u = android.net.Uri.parse(url);
            String h = u.getHost();
            if (h == null || !("https".equals(u.getScheme()) || "http".equals(u.getScheme()))) return false;
            h = h.toLowerCase(java.util.Locale.ROOT);
            for (String d : MEDIA_DOMAINS) if (h.equals(d) || h.endsWith("." + d)) return true;
        } catch (Exception ignored) { }
        return false;
    }

    private static final String[] MEDIA_DOMAINS = {"youtube.com", "youtu.be", "youtube-nocookie.com", "soundcloud.com", "bandcamp.com"};

    /** Encola la descarga en M4A. Llamar fuera del hilo de UI. */
    static int enqueueM4a(String url, String cookie) {
        if (cookie == null || !cookie.contains(COOKIE_NAME)) return AUTH;
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(BASE + "/api/download").openConnection();
            c.setInstanceFollowRedirects(false); // un 302 a /oauth2/sign_in = sesion caducada
            c.setConnectTimeout(10000);
            c.setReadTimeout(20000);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            c.setRequestProperty("Cookie", cookie);
            byte[] body = new JSONObject().put("url", url).put("format", "m4a").toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream o = c.getOutputStream()) { o.write(body); }
            int code = c.getResponseCode();
            // oauth2-proxy renueva la cookie con Set-Cookie: guardarla para no perder la sesion
            List<String> sc = c.getHeaderFields().get("Set-Cookie");
            if (sc != null) {
                CookieManager cm = CookieManager.getInstance();
                for (String s : sc) cm.setCookie(BASE, s);
                cm.flush();
            }
            if (code == 200 || code == 202) return OK;
            if (code == 301 || code == 302 || code == 401 || code == 403) return AUTH;
            return ERROR;
        } catch (Exception e) {
            return ERROR;
        }
    }
}
