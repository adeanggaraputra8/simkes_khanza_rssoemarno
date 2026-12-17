package whatsapp;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Toast notif non-modal untuk balasan WhatsApp.
 * Muncul di pojok kanan-bawah layar primer, auto-dismiss setelah 6 detik.
 * Klik = panggil onClick handler (mis. buka form yang relevan).
 */
public class NotifWA {

    private static final int W = 360;
    private static final int H = 90;
    private static final int MARGIN = 24;
    private static final int DURATION_MS = 6000;

    public static void show(String title, String body, Runnable onClick) {
        SwingUtilities.invokeLater(() -> doShow(title, body, onClick));
    }

    private static void doShow(String title, String body, Runnable onClick) {
        JWindow w = new JWindow();
        w.setAlwaysOnTop(true);
        w.setSize(W, H);

        JPanel p = new JPanel(new BorderLayout(6, 4));
        p.setBackground(new Color(40, 60, 90));
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(20, 30, 50), 1),
            BorderFactory.createEmptyBorder(10, 12, 10, 12)));

        JLabel lblIcon = new JLabel("WA");
        lblIcon.setForeground(new Color(80, 220, 120));
        lblIcon.setFont(new java.awt.Font("Tahoma", java.awt.Font.BOLD, 18));
        lblIcon.setHorizontalAlignment(SwingConstants.CENTER);
        lblIcon.setPreferredSize(new Dimension(40, 40));
        p.add(lblIcon, BorderLayout.WEST);

        JPanel center = new JPanel(new BorderLayout(2, 2));
        center.setOpaque(false);
        JLabel lblTitle = new JLabel(title);
        lblTitle.setForeground(new Color(255, 255, 255));
        lblTitle.setFont(new java.awt.Font("Tahoma", java.awt.Font.BOLD, 12));
        center.add(lblTitle, BorderLayout.NORTH);

        // Truncate body kalau terlalu panjang
        String bodyShort = body == null ? "" : body.replace("\n", " ");
        if (bodyShort.length() > 90) bodyShort = bodyShort.substring(0, 87) + "...";
        JLabel lblBody = new JLabel("<html><div style='width:240px;'>" + escapeHtml(bodyShort) + "</div></html>");
        lblBody.setForeground(new Color(220, 230, 240));
        lblBody.setFont(new java.awt.Font("Tahoma", java.awt.Font.PLAIN, 11));
        center.add(lblBody, BorderLayout.CENTER);
        p.add(center, BorderLayout.CENTER);

        w.setContentPane(p);

        // Posisi pojok kanan bawah layar primer (hindari taskbar via getMaximumWindowBounds)
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment()
            .getMaximumWindowBounds();
        if (screen == null || screen.width == 0) {
            Dimension d = Toolkit.getDefaultToolkit().getScreenSize();
            screen = new Rectangle(0, 0, d.width, d.height);
        }
        int x = screen.x + screen.width - W - MARGIN;
        int y = screen.y + screen.height - H - MARGIN;
        w.setLocation(x, y);

        // Auto-dismiss
        Timer dismiss = new Timer(DURATION_MS, e -> w.dispose());
        dismiss.setRepeats(false);
        dismiss.start();

        // Klik = trigger handler + dismiss
        p.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                w.dispose();
                if (onClick != null) {
                    try { onClick.run(); } catch (Exception ignored) {}
                }
            }
        });

        w.setVisible(true);
    }

    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
