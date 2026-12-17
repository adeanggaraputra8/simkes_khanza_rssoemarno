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
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JDialog;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * Form CRUD untuk admin edit template pesan WhatsApp.
 *
 * Layout:
 *  - Kiri: list template (modul + label)
 *  - Kanan: form editor (modul, label, isi template, daftar variable)
 *  - Footer: Simpan / Hapus / Tutup
 *
 * Variable yang bisa dipakai di template (interpolation di sisi pengirim):
 *   {nama_dokter}, {nama_pasien}, {no_rm}, {no_rawat}, {bangsal},
 *   {tgl_jam}, {kode}, {situation}, {background}, {assessment},
 *   {recommendation}, {isi_advis}, {nama_petugas}, {nama_instansi}
 */
public class DlgWATemplate extends JDialog {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final HttpClient HTTP = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5)).build();

    private final DefaultListModel<Item> listModel = new DefaultListModel<>();
    private final JList<Item> list = new JList<>(listModel);
    private final widget.TextBox txtModul = new widget.TextBox();
    private final widget.TextBox txtLabel = new widget.TextBox();
    private final widget.TextArea txtTemplate = new widget.TextArea();
    private final widget.Label lblStatus = new widget.Label();

    private static class Item {
        String modul, label, template;
        @Override public String toString() {
            return label == null || label.isEmpty()
                ? modul.toUpperCase()
                : modul.toUpperCase() + " — " + label;
        }
    }

    public DlgWATemplate(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        setTitle("Editor Template WhatsApp");
        setSize(900, 560);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(4, 4));

        // Header
        widget.panelGlass header = new widget.panelGlass();
        header.setLayout(new FlowLayout(FlowLayout.LEFT, 5, 8));
        widget.Label lblTitle = new widget.Label();
        lblTitle.setText("Master Template Pesan WhatsApp");
        lblTitle.setFont(new Font("Tahoma", Font.BOLD, 12));
        lblTitle.setPreferredSize(new Dimension(280, 23));
        header.add(lblTitle);
        widget.Button btnRefresh = new widget.Button();
        btnRefresh.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/Search-16x16.png")));
        btnRefresh.setText("Refresh");
        btnRefresh.setPreferredSize(new Dimension(110, 28));
        btnRefresh.addActionListener(e -> reload());
        header.add(btnRefresh);
        widget.Button btnNew = new widget.Button();
        btnNew.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/save-16x16.png")));
        btnNew.setText("Baru");
        btnNew.setPreferredSize(new Dimension(90, 28));
        btnNew.addActionListener(e -> {
            list.clearSelection();
            txtModul.setText(""); txtLabel.setText(""); txtTemplate.setText("");
            txtModul.setEditable(true);
        });
        header.add(btnNew);
        add(header, BorderLayout.NORTH);

        // Center: split (list | editor)
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFont(new Font("Tahoma", Font.PLAIN, 12));
        list.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            Item it = list.getSelectedValue();
            if (it != null) {
                txtModul.setText(it.modul);
                txtModul.setEditable(false); // existing modul = read-only
                txtLabel.setText(it.label);
                txtTemplate.setText(it.template);
                txtTemplate.setCaretPosition(0);
            }
        });
        widget.ScrollPane spList = new widget.ScrollPane();
        spList.setViewportView(list);
        spList.setPreferredSize(new Dimension(220, 400));

        JPanel editor = new JPanel(new BorderLayout(4, 4));
        editor.setBorder(BorderFactory.createEmptyBorder(8, 8, 4, 8));

        JPanel meta = new JPanel(new java.awt.GridBagLayout());
        java.awt.GridBagConstraints gbc = new java.awt.GridBagConstraints();
        gbc.insets = new java.awt.Insets(3, 3, 3, 6);
        gbc.anchor = java.awt.GridBagConstraints.WEST;

        widget.Label lblMod = new widget.Label();
        lblMod.setText("Modul :");
        lblMod.setPreferredSize(new Dimension(70, 22));
        gbc.gridx = 0; gbc.gridy = 0; gbc.fill = java.awt.GridBagConstraints.NONE; gbc.weightx = 0;
        meta.add(lblMod, gbc);
        txtModul.setPreferredSize(new Dimension(0, 25));
        gbc.gridx = 1; gbc.gridy = 0; gbc.fill = java.awt.GridBagConstraints.HORIZONTAL; gbc.weightx = 1;
        meta.add(txtModul, gbc);

        widget.Label lblLab = new widget.Label();
        lblLab.setText("Label :");
        lblLab.setPreferredSize(new Dimension(70, 22));
        gbc.gridx = 0; gbc.gridy = 1; gbc.fill = java.awt.GridBagConstraints.NONE; gbc.weightx = 0;
        meta.add(lblLab, gbc);
        txtLabel.setPreferredSize(new Dimension(0, 25));
        gbc.gridx = 1; gbc.gridy = 1; gbc.fill = java.awt.GridBagConstraints.HORIZONTAL; gbc.weightx = 1;
        meta.add(txtLabel, gbc);
        editor.add(meta, BorderLayout.NORTH);

        widget.Label lblTpl = new widget.Label();
        lblTpl.setText("Isi Template (gunakan {nama_pasien}, {no_rm}, {situation}, dst untuk variabel) :");
        lblTpl.setFont(new Font("Tahoma", Font.PLAIN, 11));
        lblTpl.setHorizontalAlignment(SwingConstants.LEFT);
        editor.add(lblTpl, BorderLayout.CENTER);

        txtTemplate.setLineWrap(true);
        txtTemplate.setWrapStyleWord(true);
        txtTemplate.setFont(new Font("Tahoma", Font.PLAIN, 12));
        widget.ScrollPane spTpl = new widget.ScrollPane();
        spTpl.setViewportView(txtTemplate);
        editor.add(spTpl, BorderLayout.SOUTH);
        // Center area: combine label di tengah dan TextArea expand. Pakai layout
        // alternate: panel khusus.
        JPanel centerWrap = new JPanel(new BorderLayout(2, 2));
        centerWrap.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        centerWrap.add(lblTpl, BorderLayout.NORTH);
        centerWrap.add(spTpl, BorderLayout.CENTER);
        editor.remove(lblTpl);
        editor.remove(spTpl);
        editor.add(centerWrap, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, spList, editor);
        split.setDividerLocation(230);
        add(split, BorderLayout.CENTER);

        // Footer
        widget.panelGlass foot = new widget.panelGlass();
        foot.setLayout(new FlowLayout(FlowLayout.LEFT, 5, 8));
        lblStatus.setText("Siap.");
        lblStatus.setForeground(new Color(80, 80, 80));
        lblStatus.setFont(new Font("Tahoma", Font.PLAIN, 11));
        lblStatus.setPreferredSize(new Dimension(360, 23));
        foot.add(lblStatus);

        widget.Button btnSimpan = new widget.Button();
        btnSimpan.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/save-16x16.png")));
        btnSimpan.setText("Simpan");
        btnSimpan.setPreferredSize(new Dimension(110, 30));
        btnSimpan.addActionListener(e -> save());
        foot.add(btnSimpan);

        widget.Button btnHapus = new widget.Button();
        btnHapus.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/stop_f2.png")));
        btnHapus.setText("Hapus");
        btnHapus.setPreferredSize(new Dimension(110, 30));
        btnHapus.addActionListener(e -> hapus());
        foot.add(btnHapus);

        widget.Button btnTutup = new widget.Button();
        btnTutup.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/exit.png")));
        btnTutup.setText("Tutup");
        btnTutup.setPreferredSize(new Dimension(100, 30));
        btnTutup.addActionListener(e -> dispose());
        foot.add(btnTutup);
        add(foot, BorderLayout.SOUTH);

        reload();
    }

    private static HttpRequest.Builder withAuth(HttpRequest.Builder rb) {
        String k = koneksiDB.WA_API_KEY();
        if (!k.isEmpty()) rb.header("X-API-Key", k);
        return rb;
    }

    public void reload() {
        lblStatus.setText("Memuat...");
        new Thread(() -> {
            try {
                URI uri = URI.create(koneksiDB.URLBACKENDGO() + "/api/wa/template");
                HttpRequest req = withAuth(HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(10)).GET()).build();
                HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() != 200) {
                    SwingUtilities.invokeLater(() -> lblStatus.setText("Error HTTP " + resp.statusCode()));
                    return;
                }
                JsonNode root = MAPPER.readTree(resp.body());
                JsonNode arr = root.get("data");
                java.util.List<Item> items = new java.util.ArrayList<>();
                if (arr != null && arr.isArray()) {
                    for (JsonNode n : arr) {
                        Item it = new Item();
                        it.modul = n.get("modul") == null ? "" : n.get("modul").asText();
                        it.label = n.get("label") == null ? "" : n.get("label").asText();
                        it.template = n.get("template") == null ? "" : n.get("template").asText();
                        items.add(it);
                    }
                }
                SwingUtilities.invokeLater(() -> {
                    listModel.clear();
                    for (Item it : items) listModel.addElement(it);
                    lblStatus.setText("Total: " + items.size());
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> lblStatus.setText("Error: " + ex.getMessage()));
            }
        }, "DlgWATemplate-load").start();
    }

    private void save() {
        String modul = txtModul.getText().trim().toLowerCase();
        String label = txtLabel.getText().trim();
        String tpl   = txtTemplate.getText();
        if (modul.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Modul wajib diisi.");
            return;
        }
        if (tpl.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Isi template wajib diisi.");
            return;
        }
        new Thread(() -> {
            try {
                String body = "{\"modul\":\"" + esc(modul) + "\",\"label\":\"" + esc(label)
                    + "\",\"template\":\"" + esc(tpl) + "\"}";
                URI uri = URI.create(koneksiDB.URLBACKENDGO() + "/api/wa/template");
                HttpRequest req = withAuth(HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString(body))).build();
                HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                SwingUtilities.invokeLater(() -> {
                    if (resp.statusCode() == 200) {
                        lblStatus.setText("Tersimpan: " + modul);
                        reload();
                    } else {
                        JOptionPane.showMessageDialog(this,
                            "Gagal: HTTP " + resp.statusCode() + "\n" + resp.body());
                    }
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() ->
                    JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage()));
            }
        }).start();
    }

    private void hapus() {
        Item it = list.getSelectedValue();
        if (it == null) {
            JOptionPane.showMessageDialog(this, "Pilih template di list dulu.");
            return;
        }
        int conf = JOptionPane.showConfirmDialog(this,
            "Hapus template modul '" + it.modul + "'?",
            "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (conf != JOptionPane.YES_OPTION) return;
        new Thread(() -> {
            try {
                URI uri = URI.create(koneksiDB.URLBACKENDGO() + "/api/wa/template?modul="
                    + java.net.URLEncoder.encode(it.modul, java.nio.charset.StandardCharsets.UTF_8));
                HttpRequest req = withAuth(HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(8)).DELETE()).build();
                HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                SwingUtilities.invokeLater(() -> {
                    if (resp.statusCode() == 200) {
                        lblStatus.setText("Terhapus: " + it.modul);
                        reload();
                    } else {
                        JOptionPane.showMessageDialog(this,
                            "Gagal: HTTP " + resp.statusCode());
                    }
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() ->
                    JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage()));
            }
        }).start();
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "  ");
    }
}
