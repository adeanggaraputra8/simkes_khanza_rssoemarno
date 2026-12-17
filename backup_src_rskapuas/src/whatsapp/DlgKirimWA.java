package whatsapp;

import fungsi.koneksiDB;
import javax.swing.JOptionPane;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;

/**
 * Dialog reusable untuk kirim pesan WhatsApp via gowa gateway.
 *
 * Cara pakai paling singkat:
 * <pre>
 *   DlgKirimWA dlg = new DlgKirimWA(parent, true);
 *   dlg.setNamaPenerima("dr. X");
 *   dlg.setNoTelp("081234..."); // 0xxx auto -> 62xxx
 *   dlg.setPesan("Halo dok...");
 *   dlg.setVisible(true);
 * </pre>
 *
 * Optional:
 * <pre>
 *   dlg.setJudul("::[ Kirim WA SBAR ]::");
 *   dlg.setLabelPenerima("Nama Dokter :");
 *   dlg.setDeviceId(deviceIdBangsal); // default: koneksiDB.GOWADEVICEID()
 * </pre>
 */
public class DlgKirimWA extends javax.swing.JDialog {

    private String deviceId = "";
    private String refModul = "";
    private String refId = "";
    private String noRawat = "";
    private String sentBy = "";

    public DlgKirimWA(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        initComponents();
        this.deviceId = koneksiDB.GOWADEVICEID();
        setLocationRelativeTo(parent);
    }

    public void setNamaPenerima(String nama) {
        TNamaPenerima.setText(nama == null ? "" : nama);
    }

    public void setNoTelp(String noTelp) {
        TNoTelp.setText(normalizePhone(noTelp));
    }

    /** Normalisasi nomor: strip non-digit, ubah ^0 → 62, pastikan prefix 62. */
    private static String normalizePhone(String raw) {
        if (raw == null) return "";
        String d = raw.replaceAll("[^0-9]", "");
        if (d.isEmpty()) return "";
        d = d.replaceFirst("^0+", ""); // hilangkan leading 0
        if (!d.startsWith("62")) {
            d = "62" + d;
        }
        return d;
    }

    public void setPesan(String pesan) {
        TPesan.setText(pesan == null ? "" : pesan);
        appendRefFooter();
        TPesan.setCaretPosition(0);
    }

    /**
     * Set referensi modul + id record SIMRS supaya pesan otomatis
     * disisipi footer "#MODUL-id". Dipakai backend untuk linking
     * balasan ke record asli (SBAR/TBAK/dll).
     */
    public void setRefId(String modul, String id) {
        this.refModul = modul == null ? "" : modul.toUpperCase();
        this.refId = id == null ? "" : id;
        appendRefFooter();
    }

    /** Konteks no_rawat untuk audit trail. */
    public void setNoRawat(String noRawat) {
        this.noRawat = noRawat == null ? "" : noRawat;
    }

    /** NIP/username pengirim untuk audit trail. Default: kosong. */
    public void setSentBy(String sentBy) {
        this.sentBy = sentBy == null ? "" : sentBy;
    }

    /** Tempel "#MODUL-id" di akhir pesan kalau belum ada. */
    private void appendRefFooter() {
        if (refModul.isEmpty() || refId.isEmpty()) return;
        String tag = "#" + refModul + "-" + refId;
        String txt = TPesan.getText() == null ? "" : TPesan.getText();
        if (!txt.contains(tag)) {
            String sep = txt.endsWith("\n") || txt.isEmpty() ? "" : "\n\n";
            TPesan.setText(txt + sep + tag);
        }
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = (deviceId == null || deviceId.isEmpty()) ? koneksiDB.GOWADEVICEID() : deviceId;
    }

    public void setLabelPenerima(String label) {
        lblNamaPenerima.setText(label);
    }

    public void setJudul(String judul) {
        internalFrame1.setBorder(javax.swing.BorderFactory.createTitledBorder(
            javax.swing.BorderFactory.createLineBorder(new java.awt.Color(100, 120, 200)),
            judul,
            javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
            javax.swing.border.TitledBorder.DEFAULT_POSITION,
            new java.awt.Font("Tahoma", 0, 11),
            new java.awt.Color(50, 50, 50)));
    }

    private void kirim() {
        // Normalize lagi sebelum kirim — kalau user manual edit field bisa saja masih 0xxx
        String phone = normalizePhone(TNoTelp.getText());
        if (phone.isEmpty() || phone.equals("62")) {
            JOptionPane.showMessageDialog(rootPane, "Nomor telepon belum diisi atau format tidak valid!");
            return;
        }
        TNoTelp.setText(phone);
        if (TPesan.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(rootPane, "Pesan belum diisi!");
            return;
        }
        if (deviceId == null || deviceId.trim().isEmpty()) {
            JOptionPane.showMessageDialog(rootPane, "Device ID belum di-set!");
            return;
        }
        try {
            String gowaUrl = koneksiDB.URLWAGATEWAY();
            String gowaUser = koneksiDB.USERWAGATEWAY();
            String gowaPass = koneksiDB.PASSWAGATEWAY();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
            String auth = java.util.Base64.getEncoder().encodeToString((gowaUser + ":" + gowaPass).getBytes());
            headers.set("Authorization", "Basic " + auth);
            headers.set("X-Device-Id", deviceId);

            String pesanJson = TPesan.getText().replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
            String body = "{\"phone\":\"" + phone + "\",\"message\":\"" + pesanJson + "\"}";
            HttpEntity<String> request = new HttpEntity<>(body, headers);
            org.springframework.web.client.RestTemplate restTemplate = new org.springframework.web.client.RestTemplate();
            org.springframework.http.ResponseEntity<String> resp =
                restTemplate.postForEntity(gowaUrl + "/send/message", request, String.class);

            // Log audit ke wa_outbox di backend Go (best-effort, tidak fatal kalau gagal).
            String pesanIdGowa = extractMessageId(resp.getBody());
            logOutbox(pesanIdGowa, phone, TPesan.getText());

            JOptionPane.showMessageDialog(rootPane, "WhatsApp berhasil dikirim!");
            dispose();
        } catch (org.springframework.web.client.HttpStatusCodeException e) {
            String detail = e.getResponseBodyAsString();
            JOptionPane.showMessageDialog(rootPane,
                "Gagal kirim WhatsApp: HTTP " + e.getStatusCode() + "\n" +
                (detail.length() > 300 ? detail.substring(0, 300) + "..." : detail));
            System.out.println("DlgKirimWA.kirim: " + e + " body=" + detail);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(rootPane, "Gagal kirim WhatsApp: " + e.getMessage());
            System.out.println("DlgKirimWA.kirim: " + e);
        }
    }

    /** Tarik message_id dari response gowa (best-effort regex). */
    private static String extractMessageId(String body) {
        if (body == null) return "";
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(
            "\"message_id\"\\s*:\\s*\"([^\"]+)\"").matcher(body);
        return m.find() ? m.group(1) : "";
    }

    /** POST audit ke /api/wa/outbox di backend Go. Async, swallow error. */
    private void logOutbox(String pesanIdGowa, String phone, String content) {
        final String url = koneksiDB.URLBACKENDGO() + "/api/wa/outbox";
        final String _refModul = refModul.toLowerCase();
        final String _refId = refId;
        final String _noRawat = noRawat;
        final String _sentBy = sentBy;
        final String _deviceId = deviceId;
        new Thread(() -> {
            try {
                StringBuilder b = new StringBuilder();
                b.append("{");
                b.append("\"pesan_id_gowa\":\"").append(jsonEsc(pesanIdGowa)).append("\",");
                b.append("\"device_id\":\"").append(jsonEsc(_deviceId)).append("\",");
                b.append("\"phone\":\"").append(jsonEsc(phone)).append("\",");
                b.append("\"content\":\"").append(jsonEsc(content)).append("\",");
                b.append("\"ref_modul\":\"").append(jsonEsc(_refModul)).append("\",");
                b.append("\"ref_id\":\"").append(jsonEsc(_refId)).append("\",");
                b.append("\"no_rawat\":\"").append(jsonEsc(_noRawat)).append("\",");
                b.append("\"sent_by\":\"").append(jsonEsc(_sentBy)).append("\"");
                b.append("}");
                java.net.http.HttpClient cli = java.net.http.HttpClient.newBuilder()
                    .connectTimeout(java.time.Duration.ofSeconds(4)).build();
                java.net.http.HttpRequest.Builder rb = java.net.http.HttpRequest.newBuilder(java.net.URI.create(url))
                    .timeout(java.time.Duration.ofSeconds(6))
                    .header("Content-Type", "application/json")
                    .POST(java.net.http.HttpRequest.BodyPublishers.ofString(b.toString()));
                String apiKey = koneksiDB.WA_API_KEY();
                if (!apiKey.isEmpty()) rb.header("X-API-Key", apiKey);
                java.net.http.HttpRequest req = rb.build();
                cli.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
            } catch (Exception e) {
                System.out.println("[DlgKirimWA] logOutbox error: " + e.getMessage());
            }
        }, "DlgKirimWA-outbox-log").start();
    }

    private static String jsonEsc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", " ");
    }

    @SuppressWarnings("unchecked")
    private void initComponents() {

        internalFrame1 = new widget.InternalFrame();
        panelHeader = new widget.panelGlass();
        lblNamaPenerima = new widget.Label();
        TNamaPenerima = new widget.TextBox();
        lblNoTelp = new widget.Label();
        TNoTelp = new widget.TextBox();
        lblPesan = new widget.Label();
        scrollPesan = new widget.ScrollPane();
        TPesan = new widget.TextArea();
        panelFooter = new widget.panelGlass();
        BtnKirim = new widget.Button();
        BtnKeluar = new widget.Button();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setUndecorated(true);
        setResizable(true);

        internalFrame1.setBorder(javax.swing.BorderFactory.createTitledBorder(
            javax.swing.BorderFactory.createLineBorder(new java.awt.Color(100, 120, 200)),
            "::[ Kirim WhatsApp ]::",
            javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
            javax.swing.border.TitledBorder.DEFAULT_POSITION,
            new java.awt.Font("Tahoma", 0, 11),
            new java.awt.Color(50, 50, 50)));
        internalFrame1.setVisible(true);
        internalFrame1.setLayout(new java.awt.BorderLayout(4, 4));

        // Header: Nama Penerima + No. Telpon (GridBag agar input field meregang)
        panelHeader.setLayout(new java.awt.GridBagLayout());
        panelHeader.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 10, 4, 10));
        java.awt.GridBagConstraints gbc = new java.awt.GridBagConstraints();
        gbc.insets = new java.awt.Insets(3, 3, 3, 3);
        gbc.anchor = java.awt.GridBagConstraints.WEST;

        lblNamaPenerima.setText("Nama Penerima :");
        lblNamaPenerima.setPreferredSize(new java.awt.Dimension(110, 23));
        gbc.gridx = 0; gbc.gridy = 0; gbc.fill = java.awt.GridBagConstraints.NONE; gbc.weightx = 0;
        panelHeader.add(lblNamaPenerima, gbc);

        TNamaPenerima.setName("TNamaPenerima");
        TNamaPenerima.setPreferredSize(new java.awt.Dimension(0, 25));
        gbc.gridx = 1; gbc.gridy = 0; gbc.fill = java.awt.GridBagConstraints.HORIZONTAL; gbc.weightx = 1;
        panelHeader.add(TNamaPenerima, gbc);

        lblNoTelp.setText("No.Telpon :");
        lblNoTelp.setPreferredSize(new java.awt.Dimension(110, 23));
        gbc.gridx = 0; gbc.gridy = 1; gbc.fill = java.awt.GridBagConstraints.NONE; gbc.weightx = 0;
        panelHeader.add(lblNoTelp, gbc);

        TNoTelp.setName("TNoTelp");
        TNoTelp.setPreferredSize(new java.awt.Dimension(0, 25));
        gbc.gridx = 1; gbc.gridy = 1; gbc.fill = java.awt.GridBagConstraints.HORIZONTAL; gbc.weightx = 1;
        panelHeader.add(TNoTelp, gbc);

        lblPesan.setText("Isi Pesan :");
        lblPesan.setPreferredSize(new java.awt.Dimension(110, 23));
        gbc.gridx = 0; gbc.gridy = 2; gbc.fill = java.awt.GridBagConstraints.NONE; gbc.weightx = 0;
        gbc.anchor = java.awt.GridBagConstraints.NORTHWEST;
        panelHeader.add(lblPesan, gbc);

        internalFrame1.add(panelHeader, java.awt.BorderLayout.NORTH);

        // Center: TextArea pesan dengan scroll, isi seluruh ruang
        TPesan.setColumns(20);
        TPesan.setRows(12);
        TPesan.setLineWrap(true);
        TPesan.setWrapStyleWord(true);
        TPesan.setFont(new java.awt.Font("Tahoma", 0, 12));
        TPesan.setName("TPesan");
        scrollPesan.setViewportView(TPesan);
        scrollPesan.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 10, 4, 10));
        internalFrame1.add(scrollPesan, java.awt.BorderLayout.CENTER);

        // Footer: tombol Kirim & Keluar
        panelFooter.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 5, 8));
        panelFooter.setPreferredSize(new java.awt.Dimension(0, 50));

        BtnKirim.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/item.png")));
        BtnKirim.setMnemonic('K');
        BtnKirim.setText("Kirim");
        BtnKirim.setToolTipText("Alt+K");
        BtnKirim.setPreferredSize(new java.awt.Dimension(110, 32));
        BtnKirim.addActionListener(evt -> kirim());
        panelFooter.add(BtnKirim);

        BtnKeluar.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/exit.png")));
        BtnKeluar.setMnemonic('L');
        BtnKeluar.setText("Keluar");
        BtnKeluar.setToolTipText("Alt+L");
        BtnKeluar.setPreferredSize(new java.awt.Dimension(110, 32));
        BtnKeluar.addActionListener(evt -> dispose());
        panelFooter.add(BtnKeluar);

        internalFrame1.add(panelFooter, java.awt.BorderLayout.SOUTH);

        getContentPane().setLayout(new java.awt.BorderLayout());
        getContentPane().add(internalFrame1, java.awt.BorderLayout.CENTER);

        java.awt.Dimension screen = java.awt.Toolkit.getDefaultToolkit().getScreenSize();
        setSize(screen.width / 2, screen.height / 2);
        setLocationRelativeTo(null);
    }

    private widget.InternalFrame internalFrame1;
    private widget.Label lblNamaPenerima, lblNoTelp, lblPesan;
    private widget.TextBox TNamaPenerima, TNoTelp;
    private widget.ScrollPane scrollPesan;
    private widget.TextArea TPesan;
    private widget.panelGlass panelHeader, panelFooter;
    private widget.Button BtnKirim, BtnKeluar;
}
