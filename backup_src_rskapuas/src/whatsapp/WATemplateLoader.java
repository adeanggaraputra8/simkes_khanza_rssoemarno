package whatsapp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fungsi.koneksiDB;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Helper untuk fetch template pesan dari backend Go dan interpolasi
 * variabel `{nama_var}`.
 *
 * Cache di-memory 60 detik untuk hindari network call setiap kirim WA.
 *
 * Cara pakai:
 * <pre>
 *   String tpl = WATemplateLoader.fetch("sbar", FALLBACK_SBAR);
 *   Map<String,String> vars = new HashMap<>();
 *   vars.put("nama_dokter", "dr. Aisyah");
 *   vars.put("no_rm", "000051");
 *   ...
 *   String pesan = WATemplateLoader.render(tpl, vars);
 * </pre>
 */
public class WATemplateLoader {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final HttpClient HTTP = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(4)).build();
    private static final long CACHE_MS = 60_000L;

    private static final Map<String, String> cache = new HashMap<>();
    private static final Map<String, Long> cacheAt = new HashMap<>();

    private WATemplateLoader() {}

    /**
     * Fetch template untuk modul. Kalau request gagal / tidak ada,
     * return fallback yang dipassing caller.
     */
    public static synchronized String fetch(String modul, String fallback) {
        Long t = cacheAt.get(modul);
        if (t != null && System.currentTimeMillis() - t < CACHE_MS) {
            String c = cache.get(modul);
            if (c != null) return c;
        }
        try {
            URI uri = URI.create(koneksiDB.URLBACKENDGO() + "/api/wa/template?modul=" + modul);
            HttpRequest.Builder rb = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(5)).GET();
            String key = koneksiDB.WA_API_KEY();
            if (!key.isEmpty()) rb.header("X-API-Key", key);
            HttpResponse<String> resp = HTTP.send(rb.build(), HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200) {
                JsonNode root = MAPPER.readTree(resp.body());
                JsonNode tpl = root.get("template");
                if (tpl != null && !tpl.isNull()) {
                    String s = tpl.asText();
                    cache.put(modul, s);
                    cacheAt.put(modul, System.currentTimeMillis());
                    return s;
                }
            }
        } catch (Exception ignored) {
            // network down, DB belum siap, dll — fallback ke template hardcoded.
        }
        return fallback;
    }

    /** Interpolasi {var_name} pakai map. Variabel yang tidak ada -> string kosong. */
    public static String render(String template, Map<String, String> vars) {
        if (template == null) return "";
        StringBuffer out = new StringBuffer(template.length());
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\{([a-zA-Z0-9_]+)\\}").matcher(template);
        while (m.find()) {
            String key = m.group(1);
            String val = vars.get(key);
            if (val == null) val = "";
            // Escape regex replacement chars supaya $ atau \ di value tidak ngacau
            m.appendReplacement(out, java.util.regex.Matcher.quoteReplacement(val));
        }
        m.appendTail(out);
        return out.toString();
    }
}
