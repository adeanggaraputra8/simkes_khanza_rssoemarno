package whatsapp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fungsi.koneksiDB;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;

/**
 * Singleton WebSocket client ke backend Go simrs-dt-rsnu.
 * Auto-reconnect dengan exponential backoff. Dispatch event ke listener
 * berdasarkan field "event" di JSON payload.
 *
 * Pakai:
 * <pre>
 *   // Start sekali (mis. di frmUtama saat login)
 *   WAClient.get().start();
 *
 *   // Form yang butuh: register listener saat open, unregister saat dispose
 *   WAClient.Listener l = WAClient.get().addListener("tbak_updated", node -&gt; {
 *       String kode = node.path("kode").asText();
 *       // refresh UI sesuai kode
 *   });
 *   ...
 *   // Saat form dispose:
 *   WAClient.get().removeListener(l);
 * </pre>
 *
 * Event yang di-broadcast backend (lihat handlers/wa_bridge.go):
 *   - "wa_reply"      -> ada balasan WhatsApp masuk
 *   - "tbak_updated"  -> sbar_tbak.status_konfirmasi terupdate dari balasan Ya/Tidak
 *   - "sbar_updated"  -> sbar.status_respons_dpjp terupdate karena dapat balasan
 *
 * "*" sebagai event = listen semua event.
 */
public class WAClient {

    private static final WAClient INSTANCE = new WAClient();
    public static WAClient get() { return INSTANCE; }

    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(8))
        .build();
    private final ScheduledExecutorService scheduler =
        Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "WAClient-scheduler");
            t.setDaemon(true);
            return t;
        });
    private final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();

    private volatile WebSocket ws;
    private volatile boolean started = false;
    private volatile boolean shouldRun = false;
    private volatile int backoffSec = 2;

    private WAClient() {}

    /** Hook sebuah callback untuk event tertentu. "*" = semua event. */
    public static class Listener {
        final String event;
        final Consumer<JsonNode> handler;
        Listener(String event, Consumer<JsonNode> handler) {
            this.event = event == null ? "*" : event;
            this.handler = handler;
        }
    }

    public Listener addListener(String event, Consumer<JsonNode> handler) {
        Listener l = new Listener(event, handler);
        listeners.add(l);
        return l;
    }

    public void removeListener(Listener l) {
        if (l != null) listeners.remove(l);
    }

    /** Mulai connection. Idempotent. */
    public synchronized void start() {
        if (started) return;
        started = true;
        shouldRun = true;
        connect();
    }

    public synchronized void stop() {
        shouldRun = false;
        try {
            if (ws != null) ws.sendClose(WebSocket.NORMAL_CLOSURE, "shutdown");
        } catch (Exception ignored) {}
    }

    /** Helper: hitung balasan belum dibaca via REST. Sync — panggil dari background thread. */
    public int getUnreadCount(String modul, String refId, String noRawat) {
        try {
            StringBuilder qs = new StringBuilder("?");
            if (modul != null && !modul.isEmpty()) qs.append("modul=").append(URLEncoder.encode(modul, StandardCharsets.UTF_8)).append("&");
            if (refId != null && !refId.isEmpty()) qs.append("ref_id=").append(URLEncoder.encode(refId, StandardCharsets.UTF_8)).append("&");
            if (noRawat != null && !noRawat.isEmpty()) qs.append("no_rawat=").append(URLEncoder.encode(noRawat, StandardCharsets.UTF_8));
            URI uri = URI.create(koneksiDB.URLBACKENDGO() + "/api/wa/inbox/unread-count" + qs);
            HttpRequest.Builder rb = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(5)).GET();
            String apiKey = koneksiDB.WA_API_KEY();
            if (!apiKey.isEmpty()) rb.header("X-API-Key", apiKey);
            HttpRequest req = rb.build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) return 0;
            JsonNode root = mapper.readTree(resp.body());
            JsonNode cn = root.get("count");
            return (cn == null || cn.isNull()) ? 0 : cn.asInt();
        } catch (Exception e) {
            return 0;
        }
    }

    private void connect() {
        if (!shouldRun) return;
        String backend = koneksiDB.URLBACKENDGO();
        String wsUrl = backend.replaceFirst("(?i)^http", "ws") + "/ws";
        try {
            CompletableFuture<WebSocket> fut = httpClient.newWebSocketBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .buildAsync(URI.create(wsUrl), new SocketHandler());
            fut.whenComplete((sock, ex) -> {
                if (ex != null) {
                    System.out.println("[WAClient] connect failed: " + ex.getMessage());
                    scheduleReconnect();
                } else {
                    ws = sock;
                    backoffSec = 2;
                    System.out.println("[WAClient] connected to " + wsUrl);
                }
            });
        } catch (Exception e) {
            System.out.println("[WAClient] dial error: " + e);
            scheduleReconnect();
        }
    }

    private void scheduleReconnect() {
        if (!shouldRun) return;
        int delay = backoffSec;
        if (backoffSec < 60) backoffSec *= 2;
        scheduler.schedule(this::connect, delay, TimeUnit.SECONDS);
    }

    private void dispatch(String text) {
        try {
            JsonNode root = mapper.readTree(text);
            JsonNode evNode = root.get("event");
            String event = (evNode == null || evNode.isNull()) ? "" : evNode.asText();
            for (Listener l : listeners) {
                if (l.event.equals("*") || l.event.equals(event)) {
                    SwingUtilities.invokeLater(() -> {
                        try { l.handler.accept(root); }
                        catch (Exception ex) { System.out.println("[WAClient] listener error: " + ex); }
                    });
                }
            }
        } catch (Exception e) {
            // bukan JSON valid — abaikan
        }
    }

    private class SocketHandler implements WebSocket.Listener {
        private final StringBuilder buf = new StringBuilder();

        @Override
        public void onOpen(WebSocket ws) {
            ws.request(1);
        }

        @Override
        public java.util.concurrent.CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
            buf.append(data);
            if (last) {
                String full = buf.toString();
                buf.setLength(0);
                dispatch(full);
            }
            ws.request(1);
            return null;
        }

        @Override
        public java.util.concurrent.CompletionStage<?> onClose(WebSocket ws, int statusCode, String reason) {
            System.out.println("[WAClient] closed: " + statusCode + " " + reason);
            scheduleReconnect();
            return null;
        }

        @Override
        public void onError(WebSocket ws, Throwable error) {
            System.out.println("[WAClient] error: " + error.getMessage());
            scheduleReconnect();
        }
    }
}
