/*
  By Ikhsan Saputra RS Tk.III dr. REKSODIWIRYO
 */
package modifikasi;

import bridging.ApiSatuSehat;
import bridging.SatuSehatCekNIK;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import fungsi.WarnaTable;
import fungsi.batasInput;
import fungsi.koneksiDB;
import java.awt.Dimension;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import fungsi.sekuel;
import fungsi.validasi;
import fungsi.akses;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.event.KeyEvent;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.event.DocumentEvent;
import javax.swing.text.Document;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.StyleSheet;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;

/**
 *
 * @author dosen
 */
public final class SatuSehatKirimEpisodeOfCare2 extends javax.swing.JDialog {

    private final DefaultTableModel tabMode;
    private sekuel Sequel = new sekuel();
    private validasi Valid = new validasi();
    private Connection koneksi = koneksiDB.condb();
    private PreparedStatement ps;
    private ResultSet rs;
    private int i = 0;
    private String link = "", json = "", idpasien = "", iddokter = "";
    private ApiSatuSehat api = new ApiSatuSehat();
    private HttpHeaders headers;
    private HttpEntity requestEntity;
    private ObjectMapper mapper = new ObjectMapper();
    private JsonNode root;
    private JsonNode response;
    private SatuSehatCekNIK cekViaSatuSehat = new SatuSehatCekNIK();
    private StringBuilder htmlContent;

    // ==== Mapping Jenis Episode Of Care -> kode SatuSehat + kategori ICD-10 ====
    // Kunci = kode yg dikirim ke SatuSehat, nilai = nama tampilan. Urutan (LinkedHashMap) menentukan PRIORITAS
    // bila satu kode ICD masuk ke >1 jenis (yg lebih spesifik didahulukan; aged-care yg paling luas terakhir).
    // Kode Kemkes (ANC, PNC, Neonate, TB-SO, TB-RO, CNC, CAD, CVD, CKD) memakai CodeSystem Kemkes dgn skema
    // "http" — varian "https" yg tertulis di dokumentasi DITOLAK (RuleNumber 10110 "Invalid coding system").
    // Kode huruf kecil (diab, da, pac, hacc, cacp) berasal dari CodeSystem HL7. Diuji ke staging 22 Sep 2026.
    private static final String SYS_EOC_KEMKES = "http://terminology.kemkes.go.id/CodeSystem/episodeofcare-type";
    private static final String SYS_EOC_HL7 = "http://terminology.hl7.org/CodeSystem/episodeofcare-type";
    private static final java.util.LinkedHashMap<String, String> JENIS_EOC_NAMA = new java.util.LinkedHashMap<>();
    private static final java.util.LinkedHashMap<String, String[]> JENIS_EOC_ICD = new java.util.LinkedHashMap<>();
    private static final java.util.HashMap<String, String[]> JENIS_EOC_CODING = new java.util.HashMap<>();

    static {
        regJenisEOC("ANC", "Antenatal Care", SYS_EOC_KEMKES, "Antenatal Care", "Z34,Z35,O00,O01,O02,O03,O04,O05,O06,O07,O08,O09,O10,O11,O12,O13,O14,O15,O16,O20,O21,O22,O23,O24,O25,O26,O28,O29,O30,O31,O32,O33,O34,O35,O36,O40,O41,O42,O43,O44,O45,O46,O47,O48,O60,O61,O62,O63,O64,O65,O66,O67,O68,O69");
        regJenisEOC("PNC", "Postnatal Care", SYS_EOC_KEMKES, "Postnatal Care", "Z39,O85,O86,O87,O88,O89,O90,O91,O92");
        regJenisEOC("Neonate", "Neonate", SYS_EOC_KEMKES, "Neonate", "P00,P01,P02,P03,P04,P05,P06,P07,P08,P09,P10,P11,P12,P13,P14,P15,P20,P21,P22,P23,P24,P25,P26,P27,P28,P29,P35,P36,P37,P38,P39,P50,P51,P52,P53,P54,P55,P56,P57,P58,P59,P60,P61,P70,P71,P72,P73,P74,P75,P76,P77,P78,P80,P81,P83,P90,P91,P92,P93,P94,P95,P96");
        regJenisEOC("TB-RO", "Tuberkulosis Resisten Obat", SYS_EOC_KEMKES, "Tuberkulosis Resisten Obat", "Z16");
        regJenisEOC("TB-SO", "Tuberkulosis Sensitif Obat", SYS_EOC_KEMKES, "Tuberkulosis Sensitif Obat", "A15,A16,A17,A18,A19");
        regJenisEOC("CNC", "Cancer Management Care", SYS_EOC_KEMKES, "Cancer Management Care", "C00,C01,C02,C03,C04,C05,C06,C07,C08,C09,C10,C11,C12,C13,C14,C15,C16,C17,C18,C19,C20,C21,C22,C23,C24,C25,C30,C31,C32,C33,C34,C37,C38,C39,C40,C41,C43,C44,C45,C46,C47,C48,C49,C50,C51,C52,C53,C54,C55,C56,C57,C58,C60,C61,C62,C63,C64,C65,C66,C67,C68,C69,C70,C71,C72,C73,C74,C75,C76,C77,C78,C79,C80,C81,C82,C83,C84,C85,C86,C88,C90,C91,C92,C93,C94,C95,C96,C97,D00,D01,D02,D03,D04,D05,D06,D07,D08,D09,Z51");
        regJenisEOC("CAD", "Coronary Artery Disease", SYS_EOC_KEMKES, "Coronary Arterial Disease Management Care", "I20,I21,I22,I23,I24,I25");
        regJenisEOC("CVD", "Cerebrovascular Disease", SYS_EOC_KEMKES, "Cerebrovascular Disease", "I60,I61,I62,I63,I64,I65,I66,I67,I68,I69");
        regJenisEOC("CKD", "Chronic Kidney Disease", SYS_EOC_KEMKES, "Chronic Kidney Disease", "N18,N19,Z99");
        regJenisEOC("diab", "Diabetes Program", SYS_EOC_HL7, "Post coordinated diabetes program", "E10,E11,E12,E13,E14,R73");
        regJenisEOC("da", "Drug & Alcohol Rehab", SYS_EOC_HL7, "Drug and alcohol rehabilitation", "F10,F11,F12,F13,F14,F15,F16,F17,F18,F19,T40,T41,T42,T43,T44,T45,T46,T47,T48,T49,T50");
        regJenisEOC("pac", "Post Acute Care", SYS_EOC_HL7, "Post Acute Care", "Z48,Z51,T81,T82,T83,T84,T85,T86,T87,T88");
        regJenisEOC("hacc", "Home & Community Care", SYS_EOC_HL7, "Home and Community Care", "Z51,Z74,Z75");
        regJenisEOC("cacp", "Community Aged Care", SYS_EOC_HL7, "Community-based aged care", "Z00,Z01,Z02,Z03,Z04,Z08,Z09,Z10,Z11,Z12,Z13,Z54,Z55,Z56,Z57,Z58,Z59,Z60,Z61,Z62,Z63,Z64,Z65,R54,I10,I11,I12,I13,I14,I15,I20,I21,I22,I23,I24,I25,I60,I61,I62,I63,I64,I65,I66,I67,I68,I69");
    }

    private static void regJenisEOC(String kode, String nama, String system, String display, String daftarIcd) {
        JENIS_EOC_NAMA.put(kode, nama);
        JENIS_EOC_ICD.put(kode, daftarIcd.split(","));
        JENIS_EOC_CODING.put(kode, new String[]{system, display});
    }

    /** 3 karakter awal kode ICD (kategori), setelah titik & spasi dibuang, huruf besar. */
    private static String kategoriIcd(String kdPenyakit) {
        if (kdPenyakit == null) {
            return "";
        }
        String kat = kdPenyakit.replace(".", "").trim().toUpperCase();
        return kat.length() > 3 ? kat.substring(0, 3) : kat;
    }

    /** Kembalikan {kodeJenis, namaJenis} utk sebuah kode ICD-10, atau {"",""} bila tak termapping. */
    static String[] deteksiJenisEOC(String kdPenyakit) {
        String kat = kategoriIcd(kdPenyakit);
        if (!kat.equals("")) {
            for (java.util.Map.Entry<String, String[]> e : JENIS_EOC_ICD.entrySet()) {
                for (String c : e.getValue()) {
                    if (c.equals(kat)) {
                        return new String[]{e.getKey(), JENIS_EOC_NAMA.get(e.getKey())};
                    }
                }
            }
        }
        return new String[]{"", ""};
    }

    /**
     * Id EpisodeOfCare yg dirujuk Encounter.episodeOfCare (0..*) — dipakai menu Kirim Encounter & SatuSehatBundle.
     * Sesuai panduan interoperabilitas (ANC/TB/dst.): SEMUA kunjungan selama episode berjalan merujuk episode tsb,
     * id-nya dari GET EpisodeOfCare?patient=&type=&status=active. Jenis episode diturunkan dari kode ICD diagnosa
     * kunjungan. Id lokal (satu_sehat_episodeofcare) hanya dipakai bila server membenarkan ada & pasiennya sama —
     * id yg tak dikenal membuat seluruh bundle transaction ditolak.
     */
    public static java.util.List<String> cariEpisodeUntukEncounter(ApiSatuSehat api, String link, String idPasien,
            java.util.List<String> daftarIcd, String idLokal) {
        java.util.LinkedHashSet<String> hasil = new java.util.LinkedHashSet<>();
        if (idPasien == null || idPasien.equals("")) {
            return new java.util.ArrayList<>(hasil);
        }
        java.util.LinkedHashSet<String> jenis = new java.util.LinkedHashSet<>();
        for (String kd : daftarIcd) {
            String kode = deteksiJenisEOC(kd)[0];
            if (!kode.equals("")) {
                jenis.add(kode);
            }
        }
        ObjectMapper om = new ObjectMapper();
        HttpHeaders h = new HttpHeaders();
        try {
            h.add("Authorization", "Bearer " + api.TokenSatuSehat());
        } catch (Exception e) {
            System.out.println("Notifikasi cariEpisodeUntukEncounter : " + e);
            return new java.util.ArrayList<>(hasil);
        }
        for (String kode : jenis) {
            try {
                String url = link + "/EpisodeOfCare?patient=" + idPasien + "&type=" + kode + "&status=active";
                System.out.println("URL : " + url);
                JsonNode entry = om.readTree(api.getRest().exchange(url, HttpMethod.GET, new HttpEntity(h), String.class).getBody()).path("entry");
                for (JsonNode e : entry) {
                    JsonNode r = e.path("resource");
                    if (!r.path("status").asText().equals("active") || r.path("id").asText().equals("")) {
                        continue;
                    }
                    for (JsonNode t : r.path("type")) {
                        for (JsonNode c : t.path("coding")) {
                            if (c.path("code").asText().equals(kode)) {
                                hasil.add(r.path("id").asText());
                            }
                        }
                    }
                }
            } catch (Exception e) {
                System.out.println("Notifikasi cariEpisodeUntukEncounter " + kode + " : " + e);
            }
        }
        String lokal = idLokal == null ? "" : idLokal.trim();
        if (!lokal.equals("") && !hasil.contains(lokal)) {
            try {
                JsonNode r = om.readTree(api.getRest().exchange(link + "/EpisodeOfCare/" + lokal, HttpMethod.GET, new HttpEntity(h), String.class).getBody());
                if (r.path("resourceType").asText().equals("EpisodeOfCare")
                        && r.path("patient").path("reference").asText().equals("Patient/" + idPasien)) {
                    hasil.add(lokal);
                }
            } catch (Exception e) {
                System.out.println("Notifikasi cariEpisodeUntukEncounter id lokal " + lokal + " tak dikenal server, dilewati : " + e);
            }
        }
        return new java.util.ArrayList<>(hasil);
    }

    /** Klausa SQL IN berisi semua kategori ICD-10 (3 karakter) yg termapping, mis. 'O00','O01',... */
    private static String klausaInIcd() {
        java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
        for (String[] arr : JENIS_EOC_ICD.values()) {
            for (String c : arr) {
                set.add(c);
            }
        }
        StringBuilder sb = new StringBuilder();
        for (String c : set) {
            if (sb.length() > 0) {
                sb.append(",");
            }
            sb.append("'").append(c).append("'");
        }
        return sb.toString();
    }

    /** Id deterministik (idempoten) -> re-kirim memakai id yg sama + PUT, tidak membuat duplikat di SATUSEHAT. */
    private String stableId(String type, String key) {
        String seed = type + "|" + (key == null ? "-" : key.trim());
        return java.util.UUID.nameUUIDFromBytes(seed.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
    }

    /** Normalisasi waktu lokal -> ISO SATUSEHAT (yyyy-MM-ddTHH:mm:ss+07:00). "" bila kosong/0000-00-00. */
    private String isoWaktu(String dt) {
        if (dt == null) {
            return "";
        }
        String t = dt.trim();
        if (t.equals("") || t.startsWith("0000-00-00")) {
            return "";
        }
        if (t.contains(".")) {
            t = t.substring(0, t.indexOf('.'));
        }
        if (t.contains("T") && t.contains("+")) {
            return t; // sudah ISO lengkap
        }
        if (t.contains(" ")) {
            t = t.replace(" ", "T");
        }
        if (t.length() == 10) {
            t = t + "T00:00:00";
        }
        return t + "+07:00";
    }

    /** Tambah satu entry transaction Bundle dgn request PUT (upsert) ke id deterministik. */
    private void tambahEntryBundle(ArrayNode entries, String resourceType, String id, ObjectNode resource) {
        ObjectNode entry = entries.addObject();
        entry.put("fullUrl", resourceType + "/" + id);
        entry.set("resource", resource);
        ObjectNode request = entry.putObject("request");
        request.put("method", "PUT");
        request.put("url", resourceType + "/" + id);
    }

    /**
     * Id EpisodeOfCare yg masih active utk pasien + jenis ini (dari faskes mana pun), atau "" bila tidak ada.
     * SATUSEHAT hanya mengizinkan SATU episode active per pasien per type (RuleNumber 10109/10110 "found duplicated
     * EpisodeOfCare Type with status active"), dan dokumentasi ANC meminta kunjungan berikutnya memakai ulang UUID
     * episode yg sudah ada. Pengiriman ulang dgn id yg sama pun divalidasi sebagai create, jadi wajib cek dulu.
     */
    private String cariEpisodeAktif(String idPasien, String kodeJenis) throws Exception {
        HttpHeaders h = new HttpHeaders();
        h.add("Authorization", "Bearer " + api.TokenSatuSehat());
        String url = link + "/EpisodeOfCare?patient=" + idPasien + "&type=" + kodeJenis + "&status=active";
        System.out.println("URL : " + url);
        String hasil = api.getRest().exchange(url, HttpMethod.GET, new HttpEntity(h), String.class).getBody();
        JsonNode entry = mapper.readTree(hasil).path("entry");
        for (JsonNode e : entry) {
            JsonNode r = e.path("resource");
            if (!r.path("status").asText().equals("active")) {
                continue;
            }
            for (JsonNode t : r.path("type")) {
                for (JsonNode c : t.path("coding")) {
                    if (c.path("code").asText().equals(kodeJenis)) {
                        return r.path("id").asText();
                    }
                }
            }
        }
        return "";
    }

    /** HPHT dari pengkajian kebidanan (period.start episode ANC wajib = HPHT bila ada), atau "" bila tak tersedia. */
    private String hphtPasien(String noRawat) {
        String hpht = Sequel.cariIsi("select hpht from penilaian_awal_keperawatan_kebidanan where no_rawat=? and hpht<>'0000-00-00'", noRawat);
        return hpht == null ? "" : hpht.trim();
    }

    /**
     * Simpan id episode ke tabel menu ini sekaligus ke satu_sehat_episodeofcare (tabel yg dibaca SatuSehatKirimEncounter
     * utk Encounter.episodeOfCare). Id yg sudah ada di satu_sehat_episodeofcare tidak ditimpa.
     */
    private void simpanEpisode(String noRawat, String kdPenyakit, String statusRawat, String idEncounter, String eocId) {
        Sequel.queryu2("replace into satu_sehat_episode_of_care (no_rawat,kd_penyakit,status,id_episode_of_care) values (?,?,?,?)", 4, new String[]{
            noRawat, kdPenyakit, statusRawat, eocId
        });
        Sequel.queryu2("insert into satu_sehat_episodeofcare (no_rawat,id_encounter,id_episodeofcare) values (?,?,?) "
                + "on duplicate key update id_episodeofcare=if(ifnull(id_episodeofcare,'')='',values(id_episodeofcare),id_episodeofcare)", 3, new String[]{
            noRawat, idEncounter, eocId
        });
    }

    /** Ringkas OperationOutcome jadi teks issue (tanpa duplikat) utk dialog hasil kirim. */
    private String pesanGalat(String body) {
        try {
            java.util.LinkedHashSet<String> teks = new java.util.LinkedHashSet<>();
            for (JsonNode is : mapper.readTree(body).path("issue")) {
                String t = is.path("details").path("text").asText();
                if (t.equals("")) {
                    t = is.path("diagnostics").asText();
                }
                if (!t.equals("") && !t.startsWith("Invalid resource EpisodeOfCare due to previous error")) {
                    teks.add(t);
                }
            }
            if (!teks.isEmpty()) {
                return String.join("; ", teks);
            }
        } catch (Exception e) {
            System.out.println("Notifikasi : " + e);
        }
        return body.length() > 200 ? body.substring(0, 200) : body;
    }

    /**
     * Creates new form DlgKamar
     *
     * @param parent
     * @param modal
     */
    public SatuSehatKirimEpisodeOfCare2(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        initComponents();

        this.setLocation(10, 2);
        setSize(628, 674);

        tabMode = new DefaultTableModel(null, new String[]{
            "P", "Tanggal Registrasi", "No.Rawat", "No.RM", "Nama Pasien", "No.KTP Pasien", "Stts Rawat", "Stts Lanjut",
            "Tanggal Pulang", "ID Encounter", "ICD 10", "Nama Penyakit", "ID Episode Of Care", "Jenis Episode"
        }) {
            @Override
            public boolean isCellEditable(int rowIndex, int colIndex) {
                boolean a = false;
                if (colIndex == 0) {
                    a = true;
                }
                return a;
            }
            Class[] types = new Class[]{
                java.lang.Boolean.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class,
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class,
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };

            @Override
            public Class getColumnClass(int columnIndex) {
                return types[columnIndex];
            }
        };
        tbObat.setModel(tabMode);

        //tbKamar.setDefaultRenderer(Object.class, new WarnaTable(panelJudul.getBackground(),tbKamar.getBackground()));
        tbObat.setPreferredScrollableViewportSize(new Dimension(500, 500));
        tbObat.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        for (i = 0; i < 14; i++) {
            TableColumn column = tbObat.getColumnModel().getColumn(i);
            if (i == 0) {
                column.setPreferredWidth(20);
            } else if (i == 1) {
                column.setPreferredWidth(110);
            } else if (i == 2) {
                column.setPreferredWidth(105);
            } else if (i == 3) {
                column.setPreferredWidth(70);
            } else if (i == 4) {
                column.setPreferredWidth(150);
            } else if (i == 5) {
                column.setPreferredWidth(110);
            } else if (i == 6) {
                column.setPreferredWidth(63);
            } else if (i == 7) {
                column.setPreferredWidth(63);
            } else if (i == 8) {
                column.setPreferredWidth(110);
            } else if (i == 9) {
                column.setPreferredWidth(215);
            } else if (i == 10) {
                column.setPreferredWidth(50);
            } else if (i == 11) {
                column.setPreferredWidth(225);
            } else if (i == 12) {
                column.setPreferredWidth(215);
            } else if (i == 13) {
                column.setPreferredWidth(160);
            }
        }
        tbObat.setDefaultRenderer(Object.class, new WarnaTable());

        TCari.setDocument(new batasInput((byte) 100).getKata(TCari));

        if (koneksiDB.CARICEPAT().equals("aktif")) {
            TCari.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) {
                    if (TCari.getText().length() > 2) {
                        tampil();
                    }
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    if (TCari.getText().length() > 2) {
                        tampil();
                    }
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    if (TCari.getText().length() > 2) {
                        tampil();
                    }
                }
            });
        }

        try {
            link = koneksiDB.URLFHIRSATUSEHAT();
        } catch (Exception e) {
            System.out.println("Notif : " + e);
        }

        HTMLEditorKit kit = new HTMLEditorKit();
        LoadHTML.setEditable(true);
        LoadHTML.setEditorKit(kit);
        StyleSheet styleSheet = kit.getStyleSheet();
        styleSheet.addRule(
                ".isi td{border-right: 1px solid #e2e7dd;font: 8.5px tahoma;height:12px;border-bottom: 1px solid #e2e7dd;background: #ffffff;color:#323232;}"
                + ".isi2 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#323232;}"
                + ".isi3 td{border-right: 1px solid #e2e7dd;font: 8.5px tahoma;height:12px;border-top: 1px solid #e2e7dd;background: #ffffff;color:#323232;}"
                + ".isi4 td{font: 11px tahoma;height:12px;border-top: 1px solid #e2e7dd;background: #ffffff;color:#323232;}"
                + ".isi5 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#AA0000;}"
                + ".isi6 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#FF0000;}"
                + ".isi7 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#C8C800;}"
                + ".isi8 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#00AA00;}"
                + ".isi9 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#969696;}"
        );
        Document doc = kit.createDefaultDocument();
        LoadHTML.setDocument(doc);
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPopupMenu1 = new javax.swing.JPopupMenu();
        ppPilihSemua = new javax.swing.JMenuItem();
        ppBersihkan = new javax.swing.JMenuItem();
        LoadHTML = new widget.editorpane();
        internalFrame1 = new widget.InternalFrame();
        Scroll = new widget.ScrollPane();
        tbObat = new widget.Table();
        jPanel3 = new javax.swing.JPanel();
        panelGlass8 = new widget.panelisi();
        jLabel7 = new widget.Label();
        LCount = new widget.Label();
        BtnAll = new widget.Button();
        BtnKirim = new widget.Button();
        BtnPrint = new widget.Button();
        BtnKeluar = new widget.Button();
        panelGlass9 = new widget.panelisi();
        jLabel15 = new widget.Label();
        DTPCari1 = new widget.Tanggal();
        jLabel17 = new widget.Label();
        DTPCari2 = new widget.Tanggal();
        jLabel12 = new widget.Label();
        cmbStatus = new widget.ComboBox();
        jLabel16 = new widget.Label();
        TCari = new widget.TextBox();
        BtnCari = new widget.Button();

        jPopupMenu1.setName("jPopupMenu1"); // NOI18N

        ppPilihSemua.setBackground(new java.awt.Color(255, 255, 254));
        ppPilihSemua.setFont(new java.awt.Font("Tahoma", 0, 11)); // NOI18N
        ppPilihSemua.setForeground(new java.awt.Color(50, 50, 50));
        ppPilihSemua.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/category.png"))); // NOI18N
        ppPilihSemua.setText("Pilih Semua");
        ppPilihSemua.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        ppPilihSemua.setHorizontalTextPosition(javax.swing.SwingConstants.RIGHT);
        ppPilihSemua.setName("ppPilihSemua"); // NOI18N
        ppPilihSemua.setPreferredSize(new java.awt.Dimension(150, 26));
        ppPilihSemua.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ppPilihSemuaActionPerformed(evt);
            }
        });
        jPopupMenu1.add(ppPilihSemua);

        ppBersihkan.setBackground(new java.awt.Color(255, 255, 254));
        ppBersihkan.setFont(new java.awt.Font("Tahoma", 0, 11)); // NOI18N
        ppBersihkan.setForeground(new java.awt.Color(50, 50, 50));
        ppBersihkan.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/category.png"))); // NOI18N
        ppBersihkan.setText("Hilangkan Pilihan");
        ppBersihkan.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        ppBersihkan.setHorizontalTextPosition(javax.swing.SwingConstants.RIGHT);
        ppBersihkan.setName("ppBersihkan"); // NOI18N
        ppBersihkan.setPreferredSize(new java.awt.Dimension(150, 26));
        ppBersihkan.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ppBersihkanActionPerformed(evt);
            }
        });
        jPopupMenu1.add(ppBersihkan);

        LoadHTML.setBorder(null);
        LoadHTML.setName("LoadHTML"); // NOI18N

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setIconImage(null);
        setIconImages(null);
        setUndecorated(true);
        setResizable(false);

        internalFrame1.setBorder(javax.swing.BorderFactory.createTitledBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(240, 245, 235)), "::[ Pengiriman Data Episode Of Care / Episode Kehamilan Awal ]::", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Tahoma", 0, 11), new java.awt.Color(50, 50, 50))); // NOI18N
        internalFrame1.setFont(new java.awt.Font("Tahoma", 0, 11)); // NOI18N
        internalFrame1.setName("internalFrame1"); // NOI18N
        internalFrame1.setLayout(new java.awt.BorderLayout(1, 1));

        Scroll.setComponentPopupMenu(jPopupMenu1);
        Scroll.setName("Scroll"); // NOI18N
        Scroll.setOpaque(true);

        tbObat.setComponentPopupMenu(jPopupMenu1);
        tbObat.setName("tbObat"); // NOI18N
        Scroll.setViewportView(tbObat);

        internalFrame1.add(Scroll, java.awt.BorderLayout.CENTER);

        jPanel3.setName("jPanel3"); // NOI18N
        jPanel3.setOpaque(false);
        jPanel3.setPreferredSize(new java.awt.Dimension(44, 100));
        jPanel3.setLayout(new java.awt.BorderLayout(1, 1));

        panelGlass8.setName("panelGlass8"); // NOI18N
        panelGlass8.setPreferredSize(new java.awt.Dimension(44, 44));
        panelGlass8.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 9));

        jLabel7.setText("Record :");
        jLabel7.setName("jLabel7"); // NOI18N
        jLabel7.setPreferredSize(new java.awt.Dimension(53, 23));
        panelGlass8.add(jLabel7);

        LCount.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        LCount.setText("0");
        LCount.setName("LCount"); // NOI18N
        LCount.setPreferredSize(new java.awt.Dimension(60, 23));
        panelGlass8.add(LCount);

        BtnAll.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/Search-16x16.png"))); // NOI18N
        BtnAll.setMnemonic('M');
        BtnAll.setText("Semua");
        BtnAll.setToolTipText("Alt+M");
        BtnAll.setName("BtnAll"); // NOI18N
        BtnAll.setPreferredSize(new java.awt.Dimension(100, 30));
        BtnAll.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                BtnAllActionPerformed(evt);
            }
        });
        BtnAll.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                BtnAllKeyPressed(evt);
            }
        });
        panelGlass8.add(BtnAll);

        BtnKirim.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/34.png"))); // NOI18N
        BtnKirim.setMnemonic('K');
        BtnKirim.setText("Kirim");
        BtnKirim.setToolTipText("Alt+K");
        BtnKirim.setName("BtnKirim"); // NOI18N
        BtnKirim.setPreferredSize(new java.awt.Dimension(100, 30));
        BtnKirim.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                BtnKirimActionPerformed(evt);
            }
        });
        panelGlass8.add(BtnKirim);

        BtnPrint.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/b_print.png"))); // NOI18N
        BtnPrint.setMnemonic('T');
        BtnPrint.setText("Cetak");
        BtnPrint.setToolTipText("Alt+T");
        BtnPrint.setName("BtnPrint"); // NOI18N
        BtnPrint.setPreferredSize(new java.awt.Dimension(100, 30));
        BtnPrint.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                BtnPrintActionPerformed(evt);
            }
        });
        panelGlass8.add(BtnPrint);

        BtnKeluar.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/exit.png"))); // NOI18N
        BtnKeluar.setMnemonic('K');
        BtnKeluar.setText("Keluar");
        BtnKeluar.setToolTipText("Alt+K");
        BtnKeluar.setName("BtnKeluar"); // NOI18N
        BtnKeluar.setPreferredSize(new java.awt.Dimension(100, 30));
        BtnKeluar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                BtnKeluarActionPerformed(evt);
            }
        });
        BtnKeluar.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                BtnKeluarKeyPressed(evt);
            }
        });
        panelGlass8.add(BtnKeluar);

        jPanel3.add(panelGlass8, java.awt.BorderLayout.CENTER);

        panelGlass9.setName("panelGlass9"); // NOI18N
        panelGlass9.setPreferredSize(new java.awt.Dimension(44, 44));
        panelGlass9.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 9));

        jLabel15.setText("Tgl.Registrasi :");
        jLabel15.setName("jLabel15"); // NOI18N
        jLabel15.setPreferredSize(new java.awt.Dimension(85, 23));
        panelGlass9.add(jLabel15);

        DTPCari1.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "18-12-2026" }));
        DTPCari1.setDisplayFormat("dd-MM-yyyy");
        DTPCari1.setName("DTPCari1"); // NOI18N
        DTPCari1.setOpaque(false);
        DTPCari1.setPreferredSize(new java.awt.Dimension(95, 23));
        panelGlass9.add(DTPCari1);

        jLabel17.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel17.setText("s.d.");
        jLabel17.setName("jLabel17"); // NOI18N
        jLabel17.setPreferredSize(new java.awt.Dimension(24, 23));
        panelGlass9.add(jLabel17);

        DTPCari2.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "18-12-2026" }));
        DTPCari2.setDisplayFormat("dd-MM-yyyy");
        DTPCari2.setName("DTPCari2"); // NOI18N
        DTPCari2.setOpaque(false);
        DTPCari2.setPreferredSize(new java.awt.Dimension(95, 23));
        panelGlass9.add(DTPCari2);

        jLabel12.setText("Status Kirim :");
        jLabel12.setName("jLabel12"); // NOI18N
        jLabel12.setPreferredSize(new java.awt.Dimension(120, 23));
        panelGlass9.add(jLabel12);

        cmbStatus.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Semua", "Terkirim", "Belum Terkirim" }));
        cmbStatus.setName("cmbStatus"); // NOI18N
        cmbStatus.setPreferredSize(new java.awt.Dimension(150, 23));
        panelGlass9.add(cmbStatus);

        jLabel16.setText("Key Word :");
        jLabel16.setName("jLabel16"); // NOI18N
        jLabel16.setPreferredSize(new java.awt.Dimension(70, 23));
        panelGlass9.add(jLabel16);

        TCari.setName("TCari"); // NOI18N
        TCari.setPreferredSize(new java.awt.Dimension(210, 23));
        TCari.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                TCariKeyPressed(evt);
            }
        });
        panelGlass9.add(TCari);

        BtnCari.setIcon(new javax.swing.ImageIcon(getClass().getResource("/picture/accept.png"))); // NOI18N
        BtnCari.setMnemonic('6');
        BtnCari.setToolTipText("Alt+6");
        BtnCari.setName("BtnCari"); // NOI18N
        BtnCari.setPreferredSize(new java.awt.Dimension(28, 23));
        BtnCari.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                BtnCariActionPerformed(evt);
            }
        });
        BtnCari.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                BtnCariKeyPressed(evt);
            }
        });
        panelGlass9.add(BtnCari);

        jPanel3.add(panelGlass9, java.awt.BorderLayout.PAGE_START);

        internalFrame1.add(jPanel3, java.awt.BorderLayout.PAGE_END);

        getContentPane().add(internalFrame1, java.awt.BorderLayout.CENTER);

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void BtnKeluarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnKeluarActionPerformed
        dispose();
    }//GEN-LAST:event_BtnKeluarActionPerformed

    private void BtnKeluarKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnKeluarKeyPressed
        if (evt.getKeyCode() == KeyEvent.VK_SPACE) {
            dispose();
        } else {
            Valid.pindah(evt, BtnPrint, BtnKeluar);
        }
    }//GEN-LAST:event_BtnKeluarKeyPressed

    private void BtnPrintActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnPrintActionPerformed
        this.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            htmlContent = new StringBuilder();
            htmlContent.append(
                    "<tr class='isi'>"
                    + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Tanggal Registrasi</b></td>"
                    + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>No.Rawat</b></td>"
                    + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>No.RM</b></td>"
                    + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Nama Pasien</b></td>"
                    + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>No.KTP Pasien</b></td>"
                    + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Stts Rawat</b></td>"
                    + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Stts Lanjut</b></td>"
                    + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Tanggal Pulang</b></td>"
                    + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>ID Encounter</b></td>"
                    + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>ICD 10</b></td>"
                    + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Nama Penyakit</b></td>"
                    + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>ID Episode Of Care</b></td>"
                    + "<td valign='middle' bgcolor='#FFFAFA' align='center'><b>Jenis Episode</b></td>"
                    + "</tr>"
            );
            for (i = 0; i < tabMode.getRowCount(); i++) {
                htmlContent.append("<tr class='isi'>");
                for (int k = 1; k < tabMode.getColumnCount(); k++) {
                    htmlContent.append("<td valign='top'>").append(tbObat.getValueAt(i, k)).append("</td>");
                }
                htmlContent.append("</tr>");
            }
            LoadHTML.setText(
                    "<html>"
                    + "<table width='1700px' border='0' align='center' cellpadding='1px' cellspacing='0' class='tbl_form'>"
                    + htmlContent.toString()
                    + "</table>"
                    + "</html>"
            );

            File g = new File("file2.css");
            BufferedWriter bg = new BufferedWriter(new FileWriter(g));
            bg.write(
                    ".isi td{border-right: 1px solid #e2e7dd;font: 8.5px tahoma;height:12px;border-bottom: 1px solid #e2e7dd;background: #ffffff;color:#323232;}"
                    + ".isi2 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#323232;}"
                    + ".isi3 td{border-right: 1px solid #e2e7dd;font: 8.5px tahoma;height:12px;border-top: 1px solid #e2e7dd;background: #ffffff;color:#323232;}"
                    + ".isi4 td{font: 11px tahoma;height:12px;border-top: 1px solid #e2e7dd;background: #ffffff;color:#323232;}"
                    + ".isi5 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#AA0000;}"
                    + ".isi6 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#FF0000;}"
                    + ".isi7 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#C8C800;}"
                    + ".isi8 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#00AA00;}"
                    + ".isi9 td{font: 8.5px tahoma;border:none;height:12px;background: #ffffff;color:#969696;}"
            );
            bg.close();

            File f = new File("DataSatuSehatEpisodeOfCare.html");
            BufferedWriter bw = new BufferedWriter(new FileWriter(f));
            bw.write(LoadHTML.getText().replaceAll("<head>", "<head>"
                    + "<link href=\"file2.css\" rel=\"stylesheet\" type=\"text/css\" />"
                    + "<table width='1700px' border='0' align='center' cellpadding='3px' cellspacing='0' class='tbl_form'>"
                    + "<tr class='isi2'>"
                    + "<td valign='top' align='center'>"
                    + "<font size='4' face='Tahoma'>" + akses.getnamars() + "</font><br>"
                    + akses.getalamatrs() + ", " + akses.getkabupatenrs() + ", " + akses.getpropinsirs() + "<br>"
                    + akses.getkontakrs() + ", E-mail : " + akses.getemailrs() + "<br><br>"
                    + "<font size='2' face='Tahoma'>DATA PENGIRIMAN SATU SEHAT EPISODE OF CARE<br><br></font>"
                    + "</td>"
                    + "</tr>"
                    + "</table>")
            );
            bw.close();
            Desktop.getDesktop().browse(f.toURI());
        } catch (Exception e) {
            System.out.println("Notifikasi : " + e);
        }
        this.setCursor(Cursor.getDefaultCursor());
    }//GEN-LAST:event_BtnPrintActionPerformed

    private void TCariKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_TCariKeyPressed
        if (evt.getKeyCode() == KeyEvent.VK_ENTER) {
            BtnCariActionPerformed(null);
        } else if (evt.getKeyCode() == KeyEvent.VK_PAGE_DOWN) {
            BtnCariActionPerformed(null);
        } else if (evt.getKeyCode() == KeyEvent.VK_PAGE_UP) {
            BtnKeluar.requestFocus();
        } else if (evt.getKeyCode() == KeyEvent.VK_UP) {
            tbObat.requestFocus();
        }
    }//GEN-LAST:event_TCariKeyPressed

    private void BtnCariActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnCariActionPerformed
        this.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        tampil();
        this.setCursor(Cursor.getDefaultCursor());
    }//GEN-LAST:event_BtnCariActionPerformed

    private void BtnCariKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnCariKeyPressed
        if (evt.getKeyCode() == KeyEvent.VK_SPACE) {
            BtnCariActionPerformed(null);
        } else {
            Valid.pindah(evt, TCari, BtnPrint);
        }
    }//GEN-LAST:event_BtnCariKeyPressed

    private void BtnKirimActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnKirimActionPerformed
        this.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        int terkirim = 0, tertaut = 0, gagal = 0, dilewati = 0;
        StringBuilder catatan = new StringBuilder();
        for (i = 0; i < tbObat.getRowCount(); i++) {
            if (tbObat.getValueAt(i, 0).toString().equals("true")) {
                String noRawat = tbObat.getValueAt(i, 2).toString();
                try {
                    String namaPasien = tbObat.getValueAt(i, 4).toString();
                    String statusRawat = tbObat.getValueAt(i, 7).toString();
                    String idEncounter = tbObat.getValueAt(i, 9).toString().trim();
                    String kdPenyakit = tbObat.getValueAt(i, 10).toString();
                    String namaPenyakit = tbObat.getValueAt(i, 11).toString();
                    String[] jns = deteksiJenisEOC(kdPenyakit);

                    if (!tbObat.getValueAt(i, 12).toString().trim().equals("")) {
                        dilewati++; // sudah terkirim/tertaut sebelumnya
                        continue;
                    }
                    if (idEncounter.equals("")) {
                        dilewati++;
                        catatan.append(noRawat).append(" : ID Encounter kosong, kirim Encounter dulu\n");
                        continue;
                    }
                    if (jns[0].equals("")) {
                        dilewati++;
                        catatan.append(noRawat).append(" : jenis episode ICD ").append(kdPenyakit).append(" tidak dikenali\n");
                        continue;
                    }
                    idpasien = cekViaSatuSehat.tampilIDPasien(tbObat.getValueAt(i, 5).toString());
                    if (idpasien == null || idpasien.trim().equals("")) {
                        dilewati++;
                        catatan.append(noRawat).append(" : IHS pasien tidak ditemukan\n");
                        continue;
                    }

                    // Satu episode active per pasien per jenis: bila sudah ada (kunjungan sebelumnya / faskes lain),
                    // cukup ditautkan ke kunjungan ini, tidak membuat episode baru.
                    String eocId = cariEpisodeAktif(idpasien, jns[0]);
                    if (!eocId.equals("")) {
                        System.out.println("Notifikasi : EpisodeOfCare " + jns[0] + " active sudah ada (" + eocId + ") utk " + noRawat + ", ditautkan.");
                        simpanEpisode(noRawat, kdPenyakit, statusRawat, idEncounter, eocId);
                        tertaut++;
                        continue;
                    }

                    String mulai = isoWaktu(tbObat.getValueAt(i, 1).toString()); // tgl registrasi = awal episode
                    if (jns[0].equals("ANC")) {
                        String hpht = hphtPasien(noRawat);
                        if (!hpht.equals("") && hpht.compareTo(tbObat.getValueAt(i, 1).toString()) <= 0) {
                            mulai = isoWaktu(hpht); // episode ANC dimulai sejak HPHT
                        }
                    }
                    String[] coding = JENIS_EOC_CODING.get(jns[0]);
                    String condId = stableId("ConditionEpisode", noRawat + "|" + kdPenyakit);
                    eocId = stableId("EpisodeOfCare", noRawat + "|" + kdPenyakit);

                    ObjectNode bundle = mapper.createObjectNode();
                    bundle.put("resourceType", "Bundle");
                    bundle.put("type", "transaction");
                    ArrayNode entries = bundle.putArray("entry");

                    // Condition (diagnosa) — dirujuk EpisodeOfCare.diagnosis.condition (wajib SATUSEHAT)
                    ObjectNode cond = mapper.createObjectNode();
                    cond.put("resourceType", "Condition");
                    cond.put("id", condId);
                    ObjectNode cs = cond.putObject("clinicalStatus").putArray("coding").addObject();
                    cs.put("system", "http://terminology.hl7.org/CodeSystem/condition-clinical");
                    cs.put("code", "active");
                    cs.put("display", "Active");
                    ObjectNode cat = cond.putArray("category").addObject().putArray("coding").addObject();
                    cat.put("system", "http://terminology.hl7.org/CodeSystem/condition-category");
                    cat.put("code", "encounter-diagnosis");
                    cat.put("display", "Encounter Diagnosis");
                    ObjectNode code = cond.putObject("code");
                    ObjectNode cc = code.putArray("coding").addObject();
                    cc.put("system", "http://hl7.org/fhir/sid/icd-10");
                    cc.put("code", kdPenyakit);
                    cc.put("display", namaPenyakit);
                    code.put("text", namaPenyakit);
                    ObjectNode subj = cond.putObject("subject");
                    subj.put("reference", "Patient/" + idpasien);
                    subj.put("display", namaPasien);
                    cond.putObject("encounter").put("reference", "Encounter/" + idEncounter);
                    if (!mulai.equals("")) {
                        cond.put("recordedDate", isoWaktu(tbObat.getValueAt(i, 1).toString()));
                    }
                    tambahEntryBundle(entries, "Condition", condId, cond);

                    // EpisodeOfCare
                    ObjectNode eoc = mapper.createObjectNode();
                    eoc.put("resourceType", "EpisodeOfCare");
                    eoc.put("id", eocId);
                    // identifier sengaja TIDAK dikirim: org id RS berupa UUID, system episode-of-care/{org-UUID}
                    // ditolak (RuleNumber 10458). Idempotensi cukup dari cariEpisodeAktif + id deterministik.
                    eoc.put("status", "active");
                    ObjectNode sh = eoc.putArray("statusHistory").addObject();
                    sh.put("status", "active");
                    if (!mulai.equals("")) {
                        sh.putObject("period").put("start", mulai);
                    }
                    ObjectNode tc = eoc.putArray("type").addObject().putArray("coding").addObject();
                    tc.put("system", coding[0]);
                    tc.put("code", jns[0]);
                    tc.put("display", coding[1]);
                    ObjectNode diag = eoc.putArray("diagnosis").addObject();
                    diag.putObject("condition").put("reference", "Condition/" + condId);
                    ObjectNode role = diag.putObject("role").putArray("coding").addObject();
                    role.put("system", "http://terminology.hl7.org/CodeSystem/diagnosis-role");
                    role.put("code", "AD");
                    role.put("display", "Admission diagnosis");
                    diag.put("rank", 1);
                    ObjectNode pat = eoc.putObject("patient");
                    pat.put("reference", "Patient/" + idpasien);
                    pat.put("display", namaPasien);
                    eoc.putObject("managingOrganization").put("reference", "Organization/" + koneksiDB.IDSATUSEHAT());
                    if (!mulai.equals("")) {
                        eoc.putObject("period").put("start", mulai);
                    }
                    tambahEntryBundle(entries, "EpisodeOfCare", eocId, eoc);

                    headers = new HttpHeaders();
                    headers.setContentType(MediaType.APPLICATION_JSON);
                    headers.add("Authorization", "Bearer " + api.TokenSatuSehat());
                    String payload = mapper.writeValueAsString(bundle);
                    System.out.println("URL : " + link);
                    System.out.println("Request JSON : " + payload);
                    requestEntity = new HttpEntity(payload.getBytes(java.nio.charset.StandardCharsets.UTF_8), headers);
                    try {
                        json = api.getRest().exchange(link, HttpMethod.POST, requestEntity, String.class).getBody();
                        System.out.println("Result JSON : " + json);
                        simpanEpisode(noRawat, kdPenyakit, statusRawat, idEncounter, eocId);
                        terkirim++;
                    } catch (org.springframework.web.client.HttpClientErrorException | org.springframework.web.client.HttpServerErrorException ex) {
                        System.out.println("Error EpisodeOfCare Status : " + ex.getStatusCode());
                        System.out.println("Error EpisodeOfCare Body : " + ex.getResponseBodyAsString());
                        gagal++;
                        catatan.append(noRawat).append(" : ").append(pesanGalat(ex.getResponseBodyAsString())).append("\n");
                    }
                } catch (Exception e) {
                    System.out.println("Notifikasi Bridging : " + e);
                    gagal++;
                    catatan.append(noRawat).append(" : ").append(e.getMessage()).append("\n");
                }
            }
        }
        this.setCursor(Cursor.getDefaultCursor());
        tampil();
        JOptionPane.showMessageDialog(this, "Episode baru terkirim : " + terkirim
                + "\nDitautkan ke episode active yang sudah ada : " + tertaut
                + "\nGagal : " + gagal + "\nDilewati : " + dilewati
                + (catatan.length() > 0 ? "\n\n" + (catatan.length() > 1500 ? catatan.substring(0, 1500) + "..." : catatan.toString()) : ""));
    }//GEN-LAST:event_BtnKirimActionPerformed

    private void ppPilihSemuaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ppPilihSemuaActionPerformed
        for (i = 0; i < tbObat.getRowCount(); i++) {
            tbObat.setValueAt(true, i, 0);
        }
    }//GEN-LAST:event_ppPilihSemuaActionPerformed

    private void ppBersihkanActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ppBersihkanActionPerformed
        for (i = 0; i < tbObat.getRowCount(); i++) {
            tbObat.setValueAt(false, i, 0);
        }
    }//GEN-LAST:event_ppBersihkanActionPerformed

    private void BtnAllActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnAllActionPerformed
        TCari.setText("");
        tampil();
    }//GEN-LAST:event_BtnAllActionPerformed

    private void BtnAllKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_BtnAllKeyPressed
        if (evt.getKeyCode() == KeyEvent.VK_SPACE) {
            TCari.setText("");
            tampil();
        } else {
            Valid.pindah(evt, BtnPrint, BtnKeluar);
        }
    }//GEN-LAST:event_BtnAllKeyPressed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(() -> {
            SatuSehatKirimEpisodeOfCare2 dialog = new SatuSehatKirimEpisodeOfCare2(new javax.swing.JFrame(), true);
            dialog.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosing(java.awt.event.WindowEvent e) {
                    System.exit(0);
                }
            });
            dialog.setVisible(true);
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private widget.Button BtnAll;
    private widget.Button BtnCari;
    private widget.Button BtnKeluar;
    private widget.Button BtnKirim;
    private widget.Button BtnPrint;
    private widget.Tanggal DTPCari1;
    private widget.Tanggal DTPCari2;
    private widget.Label LCount;
    private widget.editorpane LoadHTML;
    private widget.ScrollPane Scroll;
    private widget.TextBox TCari;
    private widget.ComboBox cmbStatus;
    private widget.InternalFrame internalFrame1;
    private widget.Label jLabel12;
    private widget.Label jLabel15;
    private widget.Label jLabel16;
    private widget.Label jLabel17;
    private widget.Label jLabel7;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPopupMenu jPopupMenu1;
    private widget.panelisi panelGlass8;
    private widget.panelisi panelGlass9;
    private javax.swing.JMenuItem ppBersihkan;
    private javax.swing.JMenuItem ppPilihSemua;
    private widget.Table tbObat;
    // End of variables declaration//GEN-END:variables

    private void tampil() {
        Valid.tabelKosong(tabMode);
        try {
            String queryRalan = "select reg_periksa.tgl_registrasi,reg_periksa.jam_reg,reg_periksa.no_rawat,reg_periksa.no_rkm_medis,pasien.nm_pasien,pasien.no_ktp,"
                    + "reg_periksa.stts,reg_periksa.status_lanjut,concat(pemeriksaan_ralan.tgl_perawatan,'T',pemeriksaan_ralan.jam_rawat,'+07:00') as pulang,satu_sehat_encounter.id_encounter, "
                    + "diagnosa_pasien.kd_penyakit,penyakit.nm_penyakit,ifnull(satu_sehat_episode_of_care.id_episode_of_care,'') as id_episode_of_care "
                    + "from reg_periksa inner join pasien on reg_periksa.no_rkm_medis=pasien.no_rkm_medis inner join pemeriksaan_ralan on pemeriksaan_ralan.no_rawat=reg_periksa.no_rawat "
                    + "inner join satu_sehat_encounter on satu_sehat_encounter.no_rawat=reg_periksa.no_rawat inner join diagnosa_pasien on diagnosa_pasien.no_rawat=reg_periksa.no_rawat "
                    + "inner join penyakit on diagnosa_pasien.kd_penyakit=penyakit.kd_penyakit left join satu_sehat_episode_of_care on satu_sehat_episode_of_care.no_rawat=diagnosa_pasien.no_rawat "
                    + "and satu_sehat_episode_of_care.kd_penyakit=diagnosa_pasien.kd_penyakit and satu_sehat_episode_of_care.status=diagnosa_pasien.status "
                    + "where pemeriksaan_ralan.tgl_perawatan between ? and ? "
                    + "and substring(diagnosa_pasien.kd_penyakit,1,3) in (" + klausaInIcd() + ") "
                    + (TCari.getText().equals("") ? "" : "and (reg_periksa.no_rawat like ? or reg_periksa.no_rkm_medis like ? or "
                    + "pasien.nm_pasien like ? or pasien.no_ktp like ? or diagnosa_pasien.kd_penyakit like ? or penyakit.nm_penyakit like ? or "
                    + "reg_periksa.stts like ? or reg_periksa.status_lanjut like ?)");

            String queryRanap = "select reg_periksa.tgl_registrasi,reg_periksa.jam_reg,reg_periksa.no_rawat,reg_periksa.no_rkm_medis,pasien.nm_pasien,pasien.no_ktp,"
                    + "reg_periksa.stts,reg_periksa.status_lanjut,concat(kamar_inap.tgl_keluar,'T',kamar_inap.jam_keluar,'+07:00') as pulang,satu_sehat_encounter.id_encounter, "
                    + "diagnosa_pasien.kd_penyakit,penyakit.nm_penyakit,ifnull(satu_sehat_episode_of_care.id_episode_of_care,'') as id_episode_of_care "
                    + "from reg_periksa inner join pasien on reg_periksa.no_rkm_medis=pasien.no_rkm_medis inner join kamar_inap on kamar_inap.no_rawat=reg_periksa.no_rawat "
                    + "inner join satu_sehat_encounter on satu_sehat_encounter.no_rawat=reg_periksa.no_rawat inner join diagnosa_pasien on diagnosa_pasien.no_rawat=reg_periksa.no_rawat "
                    + "inner join penyakit on diagnosa_pasien.kd_penyakit=penyakit.kd_penyakit left join satu_sehat_episode_of_care on satu_sehat_episode_of_care.no_rawat=diagnosa_pasien.no_rawat "
                    + "and satu_sehat_episode_of_care.kd_penyakit=diagnosa_pasien.kd_penyakit and satu_sehat_episode_of_care.status=diagnosa_pasien.status "
                    + "where kamar_inap.tgl_keluar between ? and ? "
                    + "and substring(diagnosa_pasien.kd_penyakit,1,3) in (" + klausaInIcd() + ") "
                    + (TCari.getText().equals("") ? "" : "and (reg_periksa.no_rawat like ? or reg_periksa.no_rkm_medis like ? or "
                    + "pasien.nm_pasien like ? or pasien.no_ktp like ? or diagnosa_pasien.kd_penyakit like ? or penyakit.nm_penyakit like ? or "
                    + "reg_periksa.stts like ? or reg_periksa.status_lanjut like ?)");

            // Add conditions based on cmbStatus selection
            if (cmbStatus.getSelectedItem().toString().equals("Terkirim")) {
                queryRalan += " and satu_sehat_episode_of_care.id_episode_of_care IS NOT NULL";
                queryRanap += " and satu_sehat_episode_of_care.id_episode_of_care IS NOT NULL";
            }

            if (cmbStatus.getSelectedItem().toString().equals("Belum Terkirim")) {
                queryRalan += " and satu_sehat_episode_of_care.id_episode_of_care IS NULL";
                queryRanap += " and satu_sehat_episode_of_care.id_episode_of_care IS NULL";
            }

            // Prepare and execute the query for Ralan
            ps = koneksi.prepareStatement(queryRalan);
            try {
                ps.setString(1, Valid.SetTgl(DTPCari1.getSelectedItem() + ""));
                ps.setString(2, Valid.SetTgl(DTPCari2.getSelectedItem() + ""));
                if (!TCari.getText().equals("")) {
                    ps.setString(3, "%" + TCari.getText() + "%");
                    ps.setString(4, "%" + TCari.getText() + "%");
                    ps.setString(5, "%" + TCari.getText() + "%");
                    ps.setString(6, "%" + TCari.getText() + "%");
                    ps.setString(7, "%" + TCari.getText() + "%");
                    ps.setString(8, "%" + TCari.getText() + "%");
                    ps.setString(9, "%" + TCari.getText() + "%");
                    ps.setString(10, "%" + TCari.getText() + "%");
                }
                rs = ps.executeQuery();
                while (rs.next()) {
                    tabMode.addRow(new Object[]{
                        false, rs.getString("tgl_registrasi") + " " + rs.getString("jam_reg"), rs.getString("no_rawat"), rs.getString("no_rkm_medis"), rs.getString("nm_pasien"),
                        rs.getString("no_ktp"), rs.getString("stts"), rs.getString("status_lanjut"), rs.getString("pulang"), rs.getString("id_encounter"), rs.getString("kd_penyakit"),
                        rs.getString("nm_penyakit"), rs.getString("id_episode_of_care"), deteksiJenisEOC(rs.getString("kd_penyakit"))[1]
                    });
                }
            } catch (Exception e) {
                System.out.println("Notif : " + e);
            } finally {
                if (rs != null) {
                    rs.close();
                }
                if (ps != null) {
                    ps.close();
                }
            }

            // Prepare and execute the query for Ranap
            ps = koneksi.prepareStatement(queryRanap);
            try {
                ps.setString(1, Valid.SetTgl(DTPCari1.getSelectedItem() + ""));
                ps.setString(2, Valid.SetTgl(DTPCari2.getSelectedItem() + ""));
                if (!TCari.getText().equals("")) {
                    ps.setString(3, "%" + TCari.getText() + "%");
                    ps.setString(4, "%" + TCari.getText() + "%");
                    ps.setString(5, "%" + TCari.getText() + "%");
                    ps.setString(6, "%" + TCari.getText() + "%");
                    ps.setString(7, "%" + TCari.getText() + "%");
                    ps.setString(8, "%" + TCari.getText() + "%");
                    ps.setString(9, "%" + TCari.getText() + "%");
                    ps.setString(10, "%" + TCari.getText() + "%");
                }
                rs = ps.executeQuery();
                while (rs.next()) {
                    tabMode.addRow(new Object[]{
                        false, rs.getString("tgl_registrasi") + " " + rs.getString("jam_reg"), rs.getString("no_rawat"), rs.getString("no_rkm_medis"), rs.getString("nm_pasien"),
                        rs.getString("no_ktp"), rs.getString("stts"), rs.getString("status_lanjut"), rs.getString("pulang"), rs.getString("id_encounter"), rs.getString("kd_penyakit"),
                        rs.getString("nm_penyakit"), rs.getString("id_episode_of_care"), deteksiJenisEOC(rs.getString("kd_penyakit"))[1]
                    });
                }
            } catch (Exception e) {
                System.out.println("Notif : " + e);
            } finally {
                if (rs != null) {
                    rs.close();
                }
                if (ps != null) {
                    ps.close();
                }
            }
        } catch (Exception e) {
            System.out.println("Notifikasi : " + e);
        }
        LCount.setText("" + tabMode.getRowCount());
    }

    private void closeResources() {
        try {
            if (rs != null) {
                rs.close();
            }
            if (ps != null) {
                ps.close();
            }
        } catch (SQLException e) {
            System.out.println("Error closing resources: " + e);
        }
    }

    public void isCek() {
        BtnKirim.setEnabled(akses.getsatu_sehat_kirim_clinicalimpression());
        BtnPrint.setEnabled(akses.getsatu_sehat_kirim_clinicalimpression());
    }

    public JTable getTable() {
        return tbObat;
    }
}
