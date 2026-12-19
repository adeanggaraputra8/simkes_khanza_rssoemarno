/*
 * Mini form CRUD untuk tabel satu_sehat_mapping_diet.
 * Pure Swing programmatic (tanpa .form) — sengaja agar ringan dan
 * tidak perlu NetBeans Form Designer.
 *
 * Pola izin akses pakai akses.getsatu_sehat_kirim_diet() (reuse permission yang ada
 * untuk modul Diet — sama scope security).
 */
package bridging;

import fungsi.akses;
import fungsi.koneksiDB;
import fungsi.sekuel;
import fungsi.validasi;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;

public class SatuSehatMapingDiet extends JDialog {

    private final DefaultTableModel tabMode;
    private final JTable tbObat;
    private final JTextField TKdDiet  = new JTextField(8);
    private final JTextField TNama    = new JTextField(28);
    private final JTextField TCode    = new JTextField(15);
    private final JTextField TDisplay = new JTextField(40);
    private final JTextField TCari    = new JTextField(20);
    private final JButton    BtnSimpan, BtnHapus, BtnCari, BtnTutup;

    private final sekuel    Sequel = new sekuel();
    private final validasi  Valid  = new validasi();
    private final Connection koneksi = koneksiDB.condb();
    private PreparedStatement ps;
    private ResultSet rs;
    private final akses akses = new akses();

    public SatuSehatMapingDiet(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        setTitle("Mapping Diet → SatuSehat (SNOMED CT)");
        setSize(900, 560);
        setLocationRelativeTo(parent);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        // ---- Table ----
        tabMode = new DefaultTableModel(new Object[]{
            "Kode Diet", "Nama Diet (lokal)", "SNOMED Code", "SNOMED Display"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tbObat = new JTable(tabMode);
        tbObat.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tbObat.setRowHeight(22);
        tbObat.getColumnModel().getColumn(0).setPreferredWidth(70);
        tbObat.getColumnModel().getColumn(1).setPreferredWidth(220);
        tbObat.getColumnModel().getColumn(2).setPreferredWidth(120);
        tbObat.getColumnModel().getColumn(3).setPreferredWidth(380);
        tbObat.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            @Override public void valueChanged(ListSelectionEvent e) {
                if (e.getValueIsAdjusting()) return;
                int row = tbObat.getSelectedRow();
                if (row < 0) return;
                TKdDiet .setText(getStr(row, 0));
                TNama   .setText(getStr(row, 1));
                TCode   .setText(getStr(row, 2));
                TDisplay.setText(getStr(row, 3));
                TKdDiet.setEditable(false); // existing row, kd_diet tidak boleh ganti
            }
        });

        // ---- Top: search bar ----
        JPanel pTop = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pTop.add(new JLabel("Cari (kd/nama/snomed):"));
        pTop.add(TCari);
        BtnCari = new JButton("Cari");
        BtnCari.addActionListener(e -> tampil());
        pTop.add(BtnCari);
        JButton BtnRefresh = new JButton("Tampilkan Semua");
        BtnRefresh.addActionListener(e -> { TCari.setText(""); tampil(); });
        pTop.add(BtnRefresh);

        // ---- Bottom: form input ----
        JPanel pForm = new JPanel(new GridBagLayout());
        pForm.setBorder(BorderFactory.createTitledBorder("Form Mapping"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 4);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0; c.gridy = 0; pForm.add(new JLabel("Kode Diet:"), c);
        c.gridx = 1; pForm.add(TKdDiet, c);
        c.gridx = 2; pForm.add(new JLabel("Nama Diet:"), c);
        c.gridx = 3; c.gridwidth = 3; pForm.add(TNama, c);
        c.gridwidth = 1;
        c.gridx = 0; c.gridy = 1; pForm.add(new JLabel("SNOMED Code:"), c);
        c.gridx = 1; pForm.add(TCode, c);
        c.gridx = 2; pForm.add(new JLabel("SNOMED Display:"), c);
        c.gridx = 3; c.gridwidth = 3; pForm.add(TDisplay, c);

        BtnSimpan = new JButton("Simpan / Update");
        BtnSimpan.addActionListener(e -> simpan());
        BtnHapus  = new JButton("Hapus");
        BtnHapus.addActionListener(e -> hapus());
        JButton BtnKosong = new JButton("Form Baru");
        BtnKosong.addActionListener(e -> kosongkan());
        BtnTutup  = new JButton("Tutup");
        BtnTutup.addActionListener(e -> dispose());

        JPanel pBtn = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        pBtn.add(BtnKosong);
        pBtn.add(BtnSimpan);
        pBtn.add(BtnHapus);
        pBtn.add(BtnTutup);

        JPanel pSouth = new JPanel(new BorderLayout());
        pSouth.add(pForm, BorderLayout.CENTER);
        pSouth.add(pBtn,  BorderLayout.SOUTH);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(pTop, BorderLayout.NORTH);
        getContentPane().add(new JScrollPane(tbObat), BorderLayout.CENTER);
        getContentPane().add(pSouth, BorderLayout.SOUTH);

        setMinimumSize(new Dimension(800, 480));
        tampil();
    }

    /** Reuse permission scope yang sudah ada untuk Diet. */
    public void isCek() {
        BtnSimpan.setEnabled(akses.getsatu_sehat_kirim_diet());
        BtnHapus .setEnabled(akses.getsatu_sehat_kirim_diet());
    }

    private String getStr(int row, int col) {
        Object v = tabMode.getValueAt(row, col);
        return v == null ? "" : v.toString();
    }

    private void kosongkan() {
        TKdDiet.setText(""); TNama.setText(""); TCode.setText(""); TDisplay.setText("");
        TKdDiet.setEditable(true);
        tbObat.clearSelection();
        TKdDiet.requestFocus();
    }

    /** Load semua diet (LEFT JOIN mapping). Termasuk diet yang belum dimapping. */
    private void tampil() {
        tabMode.setRowCount(0);
        String filter = TCari.getText().trim();
        String sql = "SELECT d.kd_diet, d.nama_diet, "
                   + "IFNULL(m.snomed_code,'') AS snomed_code, "
                   + "IFNULL(m.snomed_display,'') AS snomed_display "
                   + "FROM diet d "
                   + "LEFT JOIN satu_sehat_mapping_diet m ON m.kd_diet = d.kd_diet "
                   + (filter.isEmpty() ? "" :
                        "WHERE d.kd_diet LIKE ? OR d.nama_diet LIKE ? "
                      + "OR IFNULL(m.snomed_code,'') LIKE ? OR IFNULL(m.snomed_display,'') LIKE ? ")
                   + "ORDER BY d.kd_diet";
        try {
            ps = koneksi.prepareStatement(sql);
            if (!filter.isEmpty()) {
                String f = "%" + filter + "%";
                ps.setString(1, f); ps.setString(2, f); ps.setString(3, f); ps.setString(4, f);
            }
            rs = ps.executeQuery();
            while (rs.next()) {
                tabMode.addRow(new Object[]{
                    rs.getString("kd_diet"),
                    rs.getString("nama_diet"),
                    rs.getString("snomed_code"),
                    rs.getString("snomed_display")
                });
            }
        } catch (Exception e) {
            System.out.println("Notif tampil MapingDiet: " + e);
        } finally {
            try { if (rs != null) rs.close(); } catch (Exception ignored) {}
            try { if (ps != null) ps.close(); } catch (Exception ignored) {}
        }
    }

    /** Simpan atau update mapping. Kalau kd_diet sudah ada di tabel mapping → UPDATE, else INSERT. */
    private void simpan() {
        String kd      = TKdDiet.getText().trim();
        String code    = TCode.getText().trim();
        String display = TDisplay.getText().trim();
        if (kd.isEmpty() || code.isEmpty() || display.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Kode Diet, SNOMED Code, dan SNOMED Display wajib diisi.");
            return;
        }
        // Pastikan kd_diet ada di master diet (FK constraint)
        try (PreparedStatement chk = koneksi.prepareStatement(
                "SELECT 1 FROM diet WHERE kd_diet=?")) {
            chk.setString(1, kd);
            try (ResultSet r = chk.executeQuery()) {
                if (!r.next()) {
                    JOptionPane.showMessageDialog(this,
                        "Kode Diet '" + kd + "' tidak ada di tabel master diet.");
                    return;
                }
            }
        } catch (Exception e) {
            System.out.println("Notif cek kd_diet: " + e);
            return;
        }
        // Apakah sudah ada di mapping?
        boolean adaMapping = false;
        try (PreparedStatement chk = koneksi.prepareStatement(
                "SELECT 1 FROM satu_sehat_mapping_diet WHERE kd_diet=?")) {
            chk.setString(1, kd);
            try (ResultSet r = chk.executeQuery()) { adaMapping = r.next(); }
        } catch (Exception e) { System.out.println("Notif cek mapping: " + e); }

        try {
            String sql = adaMapping
                ? "UPDATE satu_sehat_mapping_diet SET snomed_code=?, snomed_display=? WHERE kd_diet=?"
                : "INSERT INTO satu_sehat_mapping_diet (kd_diet, snomed_code, snomed_display) VALUES (?,?,?)";
            try (PreparedStatement up = koneksi.prepareStatement(sql)) {
                if (adaMapping) {
                    up.setString(1, code);
                    up.setString(2, display);
                    up.setString(3, kd);
                } else {
                    up.setString(1, kd);
                    up.setString(2, code);
                    up.setString(3, display);
                }
                int n = up.executeUpdate();
                if (n > 0) {
                    JOptionPane.showMessageDialog(this,
                        adaMapping ? "Mapping diet '" + kd + "' diupdate."
                                   : "Mapping diet '" + kd + "' ditambahkan.");
                    kosongkan();
                    tampil();
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Gagal simpan: " + e.getMessage());
            System.out.println("Notif simpan MapingDiet: " + e);
        }
    }

    private void hapus() {
        String kd = TKdDiet.getText().trim();
        if (kd.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Pilih baris yang akan dihapus dari tabel.");
            return;
        }
        int yn = JOptionPane.showConfirmDialog(this,
                "Hapus mapping untuk kd_diet=" + kd + "?",
                "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (yn != JOptionPane.YES_OPTION) return;
        try (PreparedStatement del = koneksi.prepareStatement(
                "DELETE FROM satu_sehat_mapping_diet WHERE kd_diet=?")) {
            del.setString(1, kd);
            int n = del.executeUpdate();
            if (n > 0) {
                JOptionPane.showMessageDialog(this, "Mapping '" + kd + "' dihapus.");
                kosongkan();
                tampil();
            } else {
                JOptionPane.showMessageDialog(this, "Mapping '" + kd + "' tidak ditemukan.");
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Gagal hapus: " + e.getMessage());
            System.out.println("Notif hapus MapingDiet: " + e);
        }
    }

    public JTable getTable() { return tbObat; }
}
