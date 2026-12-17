package whatsapp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fungsi.koneksiDB;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;

/**
 * Dialog menampilkan balasan WhatsApp dari thread tertentu.
 *
 * Cara pakai:
 * <pre>
 *   DlgBalasanWA dlg = new DlgBalasanWA(parent, true);
 *   dlg.setRef("sbar", sbarId);    // atau:
 *   dlg.setNoRawat(noRawat);        // atau gabung dua-duanya
 *   dlg.tampil();
 *   dlg.setVisible(true);
 * </pre>
 */
public class DlgBalasanWA extends JDialog {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final HttpClient HTTP = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build();

    private String backendUrl = koneksiDB.URLBACKENDGO();
    private String refModul = "";
    private String refId = "";
    private String noRawat = "";

    private final DefaultTableModel tabMode;
    private final widget.Table tbBalasan;
    private final widget.Label lblStatus;
    private java.util.function.Consumer<String> onPilih;

    private static String txt(JsonNode n, String field) {
        JsonNode v = n.get(field);
        if (v == null || v.isNull()) return "";
        return v.asText();
    }

    private static HttpRequest.Builder withAuth(HttpRequest.Builder rb) {
        String apiKey = koneksiDB.WA_API_KEY();
        if (!apiKey.isEmpty()) rb.header("X-API-Key", apiKey);
        return rb;
    }

    public DlgBalasanWA(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        setTitle("Balasan WhatsApp");
        setSize(820, 480);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(4, 4));

        // Toolbar atas
        widget.panelGlass header = new widget.panelGlass();
        header.setLayout(new FlowLayout(FlowLayout.LEFT, 5, 8));
        widget.Label lblTitle = new widget.Label();
        lblTitle.setText("Balasan dari WhatsApp");
        lblTitle.setFont(new Font("Tahoma", Font.BOLD, 12));
        lblTitle.setPreferredSize(new Dimension(180, 23));
        header.add(lblTitle);
        widget.Button btnRefresh = new widget.Button();
        btnRefresh.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/Search-16x16.png")));
        btnRefresh.setText("Refresh");
        btnRefresh.setPreferredSize(new Dimension(110, 28));
        btnRefresh.addActionListener(e -> tampil());
        header.add(btnRefresh);
        add(header, BorderLayout.NORTH);

        // Tabel balasan
        tabMode = new DefaultTableModel(null, new Object[]{
            "ID", "Tanggal", "Pengirim", "Device", "Isi Pesan", "Modul", "Ref ID", "Baca"
        }) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tbBalasan = new widget.Table();
        tbBalasan.setModel(tabMode);
        tbBalasan.setAutoResizeMode(javax.swing.JTable.AUTO_RESIZE_OFF);
        int[] widths = {50, 130, 140, 80, 280, 60, 80, 50};
        for (int i = 0; i < widths.length; i++) {
            TableColumn col = tbBalasan.getColumnModel().getColumn(i);
            col.setPreferredWidth(widths[i]);
        }
        tbBalasan.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && tbBalasan.getSelectedRow() != -1) {
                    bukaDetail(tbBalasan.getSelectedRow());
                }
            }
        });
        // SPACE = pilih row → kirim isi pesan ke caller via onPilih callback
        tbBalasan.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override public void keyPressed(java.awt.event.KeyEvent e) {
                if (e.getKeyCode() == java.awt.event.KeyEvent.VK_SPACE
                        && tbBalasan.getSelectedRow() != -1
                        && onPilih != null) {
                    e.consume();
                    Object isi = tabMode.getValueAt(tbBalasan.getSelectedRow(), 4);
                    onPilih.accept(isi == null ? "" : isi.toString());
                    lblStatus.setText("Isi pesan dikirim ke form pemanggil.");
                }
            }
        });
        widget.ScrollPane sp = new widget.ScrollPane();
        sp.setViewportView(tbBalasan);
        add(sp, BorderLayout.CENTER);

        // Footer
        widget.panelGlass footer = new widget.panelGlass();
        footer.setLayout(new FlowLayout(FlowLayout.LEFT, 5, 8));
        lblStatus = new widget.Label();
        lblStatus.setText("Siap.");
        lblStatus.setFont(new Font("Tahoma", Font.PLAIN, 11));
        lblStatus.setForeground(new Color(80, 80, 80));
        lblStatus.setHorizontalAlignment(SwingConstants.LEFT);
        lblStatus.setPreferredSize(new Dimension(420, 23));
        footer.add(lblStatus);

        widget.Button btnTandai = new widget.Button();
        btnTandai.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/accept.png")));
        btnTandai.setText("Tandai Sudah Dibaca");
        btnTandai.setPreferredSize(new Dimension(170, 28));
        btnTandai.addActionListener(e -> tandaiBaca());
        footer.add(btnTandai);

        widget.Button btnKeluar = new widget.Button();
        btnKeluar.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/exit.png")));
        btnKeluar.setText("Tutup");
        btnKeluar.setPreferredSize(new Dimension(100, 28));
        btnKeluar.addActionListener(e -> dispose());
        footer.add(btnKeluar);
        add(footer, BorderLayout.SOUTH);
    }

    public void setBackendUrl(String url) {
        if (url != null && !url.isEmpty()) this.backendUrl = url.replaceAll("/$", "");
    }

    public void setRef(String modul, String id) {
        this.refModul = modul == null ? "" : modul;
        this.refId = id == null ? "" : id;
    }

    public void setNoRawat(String noRawat) {
        this.noRawat = noRawat == null ? "" : noRawat;
    }

    /**
     * Callback saat user tekan SPACE pada row terpilih: handler menerima
     * isi pesan (kolom Isi Pesan). Pakai untuk pipe konten balasan ke
     * form pemanggil, mis. TextArea TBAK di RMTbakSbar.
     */
    public void setOnPilih(java.util.function.Consumer<String> handler) {
        this.onPilih = handler;
    }

    /** Trigger fetch dari backend dan render ke tabel. */
    public void tampil() {
        lblStatus.setText("Memuat balasan...");
        tabMode.setRowCount(0);
        new Thread(() -> {
            try {
                StringBuilder qs = new StringBuilder("?limit=100");
                if (!refModul.isEmpty()) qs.append("&modul=").append(refModul);
                if (!refId.isEmpty()) qs.append("&ref_id=").append(refId);
                if (!noRawat.isEmpty()) qs.append("&no_rawat=").append(java.net.URLEncoder.encode(noRawat, "UTF-8"));
                URI uri = URI.create(backendUrl + "/api/wa/inbox" + qs);
                HttpRequest req = withAuth(HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(10))
                    .GET()).build();
                HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() != 200) {
                    SwingUtilities.invokeLater(() -> lblStatus.setText("Gagal: HTTP " + resp.statusCode()));
                    return;
                }
                JsonNode root = MAPPER.readTree(resp.body());
                JsonNode arr = root.get("data");
                List<Object[]> rows = new ArrayList<>();
                if (arr != null && arr.isArray()) {
                    for (JsonNode it : arr) {
                        rows.add(new Object[]{
                            it.path("id").asLong(),
                            txt(it, "timestamp"),
                            txt(it, "sender_jid"),
                            txt(it, "device_id"),
                            txt(it, "content"),
                            txt(it, "ref_modul"),
                            txt(it, "ref_id"),
                            it.path("status_baca").asInt() == 1 ? "✓" : ""
                        });
                    }
                }
                SwingUtilities.invokeLater(() -> {
                    for (Object[] row : rows) tabMode.addRow(row);
                    lblStatus.setText("Total balasan: " + rows.size());
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> lblStatus.setText("Error: " + ex.getMessage()));
            }
        }, "DlgBalasanWA-fetch").start();
    }

    /** Buka dialog detail (vertical layout) untuk row yang di-double-click.
     *  Auto-mark-read row tersebut sebagai bonus.
     */
    private void bukaDetail(int row) {
        Object[] vals = new Object[tabMode.getColumnCount()];
        for (int i = 0; i < vals.length; i++) {
            vals[i] = tabMode.getValueAt(row, i);
        }
        // Auto-mark-read kalau belum dibaca
        Object bacaCol = tabMode.getValueAt(row, 7);
        Object idObj = tabMode.getValueAt(row, 0);
        if (idObj instanceof Long && (bacaCol == null || !"✓".equals(bacaCol.toString()))) {
            final long id = (Long) idObj;
            final int rowIdx = row;
            new Thread(() -> {
                try {
                    java.net.URI uri = java.net.URI.create(backendUrl + "/api/wa/inbox/" + id + "/read");
                    HttpRequest req = withAuth(HttpRequest.newBuilder(uri)
                        .timeout(Duration.ofSeconds(8))
                        .POST(HttpRequest.BodyPublishers.noBody())).build();
                    HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                    SwingUtilities.invokeLater(() -> tabMode.setValueAt("✓", rowIdx, 7));
                } catch (Exception ignored) {}
            }, "DlgBalasanWA-autoread").start();
        }
        // Kolom: ID, Tanggal, Pengirim, Device, Isi Pesan, Modul, Ref ID, Baca

        JDialog detail = new JDialog(this, "Detail Balasan WhatsApp", true);
        detail.setLayout(new BorderLayout(4, 4));
        detail.setSize(640, 560);
        detail.setLocationRelativeTo(this);

        // Header: metadata field - vertical (label kiri, value kanan, satu baris per field)
        javax.swing.JPanel meta = new javax.swing.JPanel();
        meta.setLayout(new java.awt.GridBagLayout());
        meta.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 6, 10));
        java.awt.GridBagConstraints gbc = new java.awt.GridBagConstraints();
        gbc.insets = new java.awt.Insets(3, 3, 3, 8);
        gbc.anchor = java.awt.GridBagConstraints.WEST;

        String[] labels = {"ID", "Tanggal", "Pengirim", "Device", "Modul", "Ref ID", "Status Baca"};
        int[]    idx    = {0, 1, 2, 3, 5, 6, 7};
        for (int i = 0; i < labels.length; i++) {
            widget.Label l = new widget.Label();
            l.setText(labels[i] + " :");
            l.setPreferredSize(new Dimension(110, 22));
            l.setFont(new Font("Tahoma", Font.BOLD, 11));
            gbc.gridx = 0; gbc.gridy = i; gbc.fill = java.awt.GridBagConstraints.NONE; gbc.weightx = 0;
            meta.add(l, gbc);

            widget.TextBox tb = new widget.TextBox();
            tb.setText(vals[idx[i]] == null ? "" : vals[idx[i]].toString());
            tb.setEditable(false);
            tb.setPreferredSize(new Dimension(0, 23));
            gbc.gridx = 1; gbc.gridy = i; gbc.fill = java.awt.GridBagConstraints.HORIZONTAL; gbc.weightx = 1;
            meta.add(tb, gbc);
        }
        detail.add(meta, BorderLayout.NORTH);

        // Center: Isi Pesan — TextArea besar, line wrap
        javax.swing.JPanel center = new javax.swing.JPanel(new BorderLayout(4, 4));
        center.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 10, 4, 10));
        widget.Label lblIsi = new widget.Label();
        lblIsi.setText("Isi Pesan :");
        lblIsi.setFont(new Font("Tahoma", Font.BOLD, 11));
        lblIsi.setHorizontalAlignment(SwingConstants.LEFT);
        center.add(lblIsi, BorderLayout.NORTH);

        widget.TextArea taIsi = new widget.TextArea();
        taIsi.setLineWrap(true);
        taIsi.setWrapStyleWord(true);
        taIsi.setEditable(false);
        taIsi.setFont(new Font("Tahoma", Font.PLAIN, 12));
        taIsi.setText(vals[4] == null ? "" : vals[4].toString());
        taIsi.setCaretPosition(0);
        widget.ScrollPane spIsi = new widget.ScrollPane();
        spIsi.setViewportView(taIsi);
        center.add(spIsi, BorderLayout.CENTER);
        detail.add(center, BorderLayout.CENTER);

        // Footer: tombol Tutup
        widget.panelGlass foot = new widget.panelGlass();
        foot.setLayout(new FlowLayout(FlowLayout.RIGHT, 5, 8));
        widget.Button btnTutup = new widget.Button();
        btnTutup.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/exit.png")));
        btnTutup.setText("Tutup");
        btnTutup.setPreferredSize(new Dimension(110, 30));
        btnTutup.addActionListener(e -> detail.dispose());
        foot.add(btnTutup);
        detail.add(foot, BorderLayout.SOUTH);

        detail.setVisible(true);
    }

    private void tandaiBaca() {
        int row = tbBalasan.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris balasan terlebih dahulu.");
            return;
        }
        Long id = (Long) tabMode.getValueAt(row, 0);
        new Thread(() -> {
            try {
                URI uri = URI.create(backendUrl + "/api/wa/inbox/" + id + "/read");
                HttpRequest req = withAuth(HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(8))
                    .POST(HttpRequest.BodyPublishers.noBody())).build();
                HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() == 200) {
                    SwingUtilities.invokeLater(() -> {
                        tabMode.setValueAt("✓", row, 7);
                        lblStatus.setText("Tandai sukses untuk id=" + id);
                    });
                } else {
                    SwingUtilities.invokeLater(() ->
                        lblStatus.setText("Gagal: HTTP " + resp.statusCode()));
                }
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> lblStatus.setText("Error: " + ex.getMessage()));
            }
        }).start();
    }
}
