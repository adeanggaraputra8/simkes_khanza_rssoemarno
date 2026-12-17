package rekammedis;

import fungsi.koneksiDB;
import fungsi.sekuel;
import fungsi.validasi;
import fungsi.akses;
import java.awt.*;
import java.awt.event.*;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.swing.*;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.StyleSheet;

/**
 * Status Validasi SBAR
 * Menampilkan laporan HTML berisi data SBAR beserta status validasinya.
 *
 * Catatan: Memerlukan tabel validasi_sbar di database:
 * CREATE TABLE validasi_sbar (
 *   no_rawat varchar(17) NOT NULL,
 *   tgl_perawatan date NOT NULL,
 *   jam_rawat varchar(8) NOT NULL,
 *   nik_validator varchar(20) DEFAULT NULL,
 *   tgl_validasi date DEFAULT NULL,
 *   jam_validasi varchar(8) DEFAULT NULL,
 *   status_validasi varchar(20) DEFAULT NULL,
 *   PRIMARY KEY (no_rawat,tgl_perawatan,jam_rawat)
 * );
 */
public class StatusValidasiSbar extends JDialog {

    private sekuel Sequel = new sekuel();
    private validasi Valid = new validasi();
    private Connection koneksi = koneksiDB.condb();
    private PreparedStatement ps, ps2;
    private ResultSet rs, rs2;
    private String noRawat = "";

    private widget.InternalFrame internalFrame1;
    private widget.panelisi panelisi1;
    private widget.Label label11, label18, jLabel6, label9;
    private widget.Tanggal Tgl1, Tgl2;
    private widget.TextBox TCari;
    private widget.Button btnCari, BtnAll, BtnPrint, BtnKeluar;
    private widget.ScrollPane Scroll;
    private widget.editorpane LoadHTML;

    public StatusValidasiSbar(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        initComponents();
        setSize(1285, 674);

        HTMLEditorKit kit = new HTMLEditorKit();
        LoadHTML.setEditable(true);
        LoadHTML.setEditorKit(kit);
        StyleSheet styleSheet = kit.getStyleSheet();
        styleSheet.addRule(
                ".isi td{border-right:1px solid #e2e7dd;font:8.5px tahoma;height:12px;border-bottom:1px solid #e2e7dd;background:#ffffff;color:#323232;}"
                + ".isi2 td{font:8.5px tahoma;height:12px;background:#ffffff;color:#323232;}"
        );
        javax.swing.text.Document doc = kit.createDefaultDocument();
        LoadHTML.setDocument(doc);
    }

    private void initComponents() {
        internalFrame1 = new widget.InternalFrame();
        panelisi1 = new widget.panelisi();
        label11 = new widget.Label();
        Tgl1 = new widget.Tanggal();
        label18 = new widget.Label();
        Tgl2 = new widget.Tanggal();
        jLabel6 = new widget.Label();
        TCari = new widget.TextBox();
        btnCari = new widget.Button();
        BtnAll = new widget.Button();
        label9 = new widget.Label();
        BtnPrint = new widget.Button();
        BtnKeluar = new widget.Button();
        Scroll = new widget.ScrollPane();
        LoadHTML = new widget.editorpane();

        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setUndecorated(true);
        setResizable(false);
        addWindowListener(new WindowAdapter() {
            public void windowOpened(WindowEvent evt) { prosesCari(); }
        });

        internalFrame1.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(240, 245, 235)),
                "::[ Status Validasi SBAR ]::",
                javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
                javax.swing.border.TitledBorder.DEFAULT_POSITION,
                new Font("Helvetica Neue", 0, 13), new Color(50, 50, 50)));
        internalFrame1.setLayout(new BorderLayout(1, 1));

        panelisi1.setPreferredSize(new Dimension(100, 56));
        panelisi1.setLayout(new FlowLayout(FlowLayout.LEFT, 5, 9));

        label11.setText("Tanggal :"); label11.setPreferredSize(new Dimension(55, 23)); panelisi1.add(label11);
        Tgl1.setDisplayFormat("dd-MM-yyyy"); Tgl1.setPreferredSize(new Dimension(95, 23)); panelisi1.add(Tgl1);
        label18.setText("s.d."); label18.setPreferredSize(new Dimension(30, 23)); panelisi1.add(label18);
        Tgl2.setDisplayFormat("dd-MM-yyyy"); Tgl2.setPreferredSize(new Dimension(95, 23)); panelisi1.add(Tgl2);
        jLabel6.setText("Key Word :"); jLabel6.setPreferredSize(new Dimension(70, 23)); panelisi1.add(jLabel6);

        TCari.setPreferredSize(new Dimension(160, 23));
        TCari.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) prosesCari();
            }
        });
        panelisi1.add(TCari);

        btnCari.setIcon(new ImageIcon(getClass().getResource("/picture/accept.png")));
        btnCari.setMnemonic('2'); btnCari.setToolTipText("Alt+2");
        btnCari.setPreferredSize(new Dimension(28, 23));
        btnCari.addActionListener(e -> prosesCari());
        panelisi1.add(btnCari);

        BtnAll.setIcon(new ImageIcon(getClass().getResource("/picture/Search-16x16.png")));
        BtnAll.setMnemonic('M'); BtnAll.setToolTipText("Alt+M");
        BtnAll.setPreferredSize(new Dimension(28, 23));
        BtnAll.addActionListener(e -> { TCari.setText(""); prosesCari(); });
        panelisi1.add(BtnAll);

        label9.setPreferredSize(new Dimension(20, 30)); panelisi1.add(label9);

        BtnPrint.setIcon(new ImageIcon(getClass().getResource("/picture/b_print.png")));
        BtnPrint.setMnemonic('T'); BtnPrint.setText("Cetak"); BtnPrint.setToolTipText("Alt+T");
        BtnPrint.setPreferredSize(new Dimension(100, 30));
        BtnPrint.addActionListener(e -> cetakLaporan());
        panelisi1.add(BtnPrint);

        BtnKeluar.setIcon(new ImageIcon(getClass().getResource("/picture/exit.png")));
        BtnKeluar.setMnemonic('K'); BtnKeluar.setText("Keluar"); BtnKeluar.setToolTipText("Alt+K");
        BtnKeluar.setPreferredSize(new Dimension(100, 30));
        BtnKeluar.addActionListener(e -> dispose());
        panelisi1.add(BtnKeluar);

        internalFrame1.add(panelisi1, BorderLayout.PAGE_END);

        Scroll.setOpaque(true);
        LoadHTML.setBorder(null);
        Scroll.setViewportView(LoadHTML);
        internalFrame1.add(Scroll, BorderLayout.CENTER);

        getContentPane().add(internalFrame1, BorderLayout.CENTER);
        pack();
    }

    private void prosesCari() {
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            StringBuilder html = new StringBuilder();
            html.append("<tr class='isi'>"
                    + "<td align='center' width='5%'><b>Tgl.Reg</b></td>"
                    + "<td align='center' width='8%'><b>No.Rawat</b></td>"
                    + "<td align='center' width='8%'><b>No.RM</b></td>"
                    + "<td align='center' width='14%'><b>Nama Pasien</b></td>"
                    + "<td align='center' width='3%'><b>Status</b></td>"
                    + "<td align='center' width='62%'><b>SBAR</b></td>"
                    + "</tr>");

            String sql = "select reg_periksa.no_rawat,reg_periksa.tgl_registrasi,reg_periksa.no_rkm_medis,"
                    + "pasien.nm_pasien,pasien.jk,concat(reg_periksa.umurdaftar,' ',reg_periksa.sttsumur) as umur,"
                    + "reg_periksa.status_lanjut "
                    + "from reg_periksa inner join pasien on reg_periksa.no_rkm_medis=pasien.no_rkm_medis "
                    + "where reg_periksa.no_rawat='" + noRawat + "'"
                    + (TCari.getText().trim().isEmpty() ? "" :
                       " and (reg_periksa.no_rawat like ? or reg_periksa.no_rkm_medis like ? or pasien.nm_pasien like ?)")
                    + " order by reg_periksa.tgl_registrasi";

            ps = koneksi.prepareStatement(sql);
            try {
                if (!TCari.getText().trim().isEmpty()) {
                    ps.setString(1, "%" + TCari.getText().trim() + "%");
                    ps.setString(2, "%" + TCari.getText().trim() + "%");
                    ps.setString(3, "%" + TCari.getText().trim() + "%");
                }
                rs = ps.executeQuery();
                while (rs.next()) {
                    html.append("<tr class='isi'>"
                            + "<td align='center'>" + rs.getString("tgl_registrasi") + "</td>"
                            + "<td align='center'>" + rs.getString("no_rawat") + "</td>"
                            + "<td align='center'>" + rs.getString("no_rkm_medis") + "</td>"
                            + "<td align='left'>" + rs.getString("nm_pasien") + " / " + rs.getString("jk") + " / " + rs.getString("umur") + "</td>"
                            + "<td align='center'>" + rs.getString("status_lanjut") + "</td>"
                            + "<td valign='top'><table width='100%' border='0' cellpadding='2px' cellspacing='0'>");

                    String sqlSbar = "select sbar.tgl_perawatan,sbar.jam_rawat,sbar.situation,sbar.background,"
                            + "sbar.assesment,sbar.recommendation,sbar.nip,petugas.nama,"
                            + "vs.nik_validator,pv.nama as namavalidator,vs.tgl_validasi,vs.jam_validasi,vs.status_validasi "
                            + "from sbar inner join petugas on sbar.nip=petugas.nip "
                            + "left join validasi_sbar vs on vs.no_rawat=sbar.no_rawat "
                            + "  and vs.tgl_perawatan=sbar.tgl_perawatan and vs.jam_rawat=sbar.jam_rawat "
                            + "left join petugas pv on vs.nik_validator=pv.nip "
                            + "where sbar.no_rawat='" + rs.getString("no_rawat") + "' "
                            + "order by sbar.tgl_perawatan,sbar.jam_rawat";

                    try {
                        rs2 = koneksi.prepareStatement(sqlSbar).executeQuery();
                        if (rs2.next()) {
                            html.append("<tr class='isi'>"
                                    + "<td align='center' width='8%' bgcolor='#FFFAF8'><b>Tanggal</b></td>"
                                    + "<td align='center' width='20%' bgcolor='#FFFAF8'><b>Perawat</b></td>"
                                    + "<td align='center' width='13%' bgcolor='#FFFAF8'><b>S (Situation)</b></td>"
                                    + "<td align='center' width='13%' bgcolor='#FFFAF8'><b>B (Background)</b></td>"
                                    + "<td align='center' width='13%' bgcolor='#FFFAF8'><b>A (Assessment)</b></td>"
                                    + "<td align='center' width='13%' bgcolor='#FFFAF8'><b>R (Recommendation)</b></td>"
                                    + "<td align='center' width='20%' bgcolor='#FFFAF8'><b>Validasi</b></td>"
                                    + "</tr>");
                            rs2.beforeFirst();
                            while (rs2.next()) {
                                String gbrverif = rs2.getString("nik_validator") != null
                                        ? "<img src='http://" + koneksiDB.HOSTHYBRIDWEB() + ":" + koneksiDB.PORTWEB() + "/" + koneksiDB.HYBRIDWEB() + "/images/verif.png' width='80' height='40'/>"
                                        : "<img src='http://" + koneksiDB.HOSTHYBRIDWEB() + ":" + koneksiDB.PORTWEB() + "/" + koneksiDB.HYBRIDWEB() + "/images/notverif.png' width='80' height='40'/>";
                                html.append("<tr class='isi'>"
                                        + "<td align='center'>" + rs2.getString("tgl_perawatan") + "<br>" + rs2.getString("jam_rawat") + "</td>"
                                        + "<td valign='top'>" + rs2.getString("nama") + "</td>"
                                        + "<td valign='top'>" + nullSafe(rs2.getString("situation")) + "</td>"
                                        + "<td valign='top'>" + nullSafe(rs2.getString("background")) + "</td>"
                                        + "<td valign='top'>" + nullSafe(rs2.getString("assesment")) + "</td>"
                                        + "<td valign='top'>" + nullSafe(rs2.getString("recommendation")) + "</td>"
                                        + "<td align='center'>" + gbrverif + "<br>" + nullSafe(rs2.getString("namavalidator"))
                                        + "<br>" + nullSafe(rs2.getString("tgl_validasi")) + "</td>"
                                        + "</tr>");
                            }
                        }
                    } catch (Exception e) {
                        System.out.println("StatusValidasiSbar inner: " + e);
                    } finally {
                        if (rs2 != null) rs2.close();
                    }
                    html.append("</table></td></tr>");
                }
            } catch (Exception e) {
                System.out.println("StatusValidasiSbar: " + e);
            } finally {
                if (rs != null) rs.close();
                if (ps != null) ps.close();
            }

            LoadHTML.setText("<html><table width='100%' border='0' cellpadding='3px' cellspacing='0' class='tbl_form'>"
                    + html + "</table></html>");
        } catch (Exception e) {
            System.out.println("StatusValidasiSbar prosesCari: " + e);
        }
        setCursor(Cursor.getDefaultCursor());
    }

    private String nullSafe(String s) {
        return s == null ? "-" : s;
    }

    private void cetakLaporan() {
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            File g = new File("file2.css");
            BufferedWriter bg = new BufferedWriter(new FileWriter(g));
            bg.write(".isi td{border-right:1px solid #e2e7dd;font:11px tahoma;height:12px;border-bottom:1px solid #e2e7dd;background:#ffffff;color:#323232;}"
                    + ".isi2 td{font:11px tahoma;height:12px;background:#ffffff;color:#323232;}");
            bg.close();
            File f = new File("StatusValidasiSbar.html");
            BufferedWriter bw = new BufferedWriter(new FileWriter(f));
            bw.write(LoadHTML.getText().replaceAll("<head>",
                    "<head><link href=\"file2.css\" rel=\"stylesheet\" type=\"text/css\" />"
                    + "<table width='100%' border='0' cellpadding='3px' cellspacing='0'>"
                    + "<tr class='isi2'><td align='center'>"
                    + "<font size='4'>" + akses.getnamars() + "</font><br>"
                    + akses.getalamatrs() + "<br>STATUS VALIDASI SBAR</td></tr></table>"));
            bw.close();
            Desktop.getDesktop().browse(f.toURI());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Error cetak: " + e.getMessage());
        }
        setCursor(Cursor.getDefaultCursor());
    }

    public void isCek() {
        BtnPrint.setEnabled(akses.getharian_klasifikasi_pasien_ranap());
    }

    public void setNoRawat(String noRawat, String keyword) {
        this.noRawat = noRawat;
        TCari.setText(keyword);
        prosesCari();
    }

    public static void main(String args[]) {
        EventQueue.invokeLater(() -> {
            StatusValidasiSbar dialog = new StatusValidasiSbar(new JFrame(), true);
            dialog.addWindowListener(new WindowAdapter() {
                @Override public void windowClosing(WindowEvent e) { System.exit(0); }
            });
            dialog.setVisible(true);
        });
    }
}
