package fungsi;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public final class IsoTime {

    private static final ZoneId WIB = ZoneId.of("Asia/Jakarta");
    private static final DateTimeFormatter OUT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");
    private static final DateTimeFormatter IN_T =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private static final DateTimeFormatter IN_SPACE =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private IsoTime() { /* utility */ }


    public static String toUtc(String wibDateTime) {
        if (wibDateTime == null) return "";
        String s = wibDateTime.trim();
        if (s.isEmpty() || s.startsWith("0000")) return "";
        try {
            String normalized = s.contains("T") ? s : s.replace(" ", "T");
            if (normalized.length() > 19) normalized = normalized.substring(0, 19);
            LocalDateTime ldt;
            try {
                ldt = LocalDateTime.parse(normalized, IN_T);
            } catch (Exception e) {
                ldt = LocalDateTime.parse(normalized.replace("T", " "), IN_SPACE);
            }
            return ldt.atZone(WIB).withZoneSameInstant(ZoneOffset.UTC).format(OUT);
        } catch (Exception e) {
            return s.replace(" ", "T") + "+07:00";
        }
    }


    public static String toUtc(String tglWib, String jamWib) {
        if (tglWib == null || jamWib == null) return "";
        String t = tglWib.trim();
        String j = jamWib.trim();
       if (t.isEmpty() || j.isEmpty() || t.startsWith("0000")) return "";
        if (j.length() == 5) j = j + ":00";       // HH:mm → HH:mm:00
        else if (j.length() == 8) { /* HH:mm:ss OK */ }
        else if (j.length() < 5)  j = (j + ":00:00").substring(0, 8);
        return toUtc(t + "T" + j);
    }

    /**
     * Waktu sekarang dalam ISO UTC, untuk Observation.issued
     * (waktu data dikirim/dirilis — dibedakan dari effectiveDateTime = waktu klinis).
     */
    public static String nowUtc() {
        return java.time.ZonedDateTime.now(ZoneOffset.UTC).withNano(0).format(OUT);
    }
}