
package fungsi;

import java.awt.Color;
import java.awt.Component;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;

public class WarnaTableKamarInapEWS extends DefaultTableCellRenderer {

    private sekuel Sequel = new sekuel();

    @Override
    public Component getTableCellRendererComponent(
            JTable table, Object value, boolean isSelected,
            boolean hasFocus, int row, int column) {

        Component component = super.getTableCellRendererComponent(
                table, value, isSelected, hasFocus, row, column);

        // Hormati warna seleksi JTable
        if (isSelected) {
            return component;
        }

        // Warna dasar selang-seling
        Color warnaDasar = (row % 2 == 1)
                ? new Color(247, 255, 243)
                : Color.WHITE;

        component.setBackground(warnaDasar);
        component.setForeground(Color.BLACK);

        if (table.getValueAt(row, 0) != null) {

            String norawat = table.getValueAt(row, 0).toString()
                    .replace("'", "''");

            String sql = "SELECT "
                    + "(SELECT COUNT(*) FROM pemantauan_pews_dewasa "
                    + "WHERE no_rawat='" + norawat + "') + "
                    + "(SELECT COUNT(*) FROM pemantauan_pews_anak "
                    + "WHERE no_rawat='" + norawat + "') + "
                    + "(SELECT COUNT(*) FROM pemantauan_ews_neonatus "
                    + "WHERE no_rawat='" + norawat + "')";

            if (Sequel.cariInteger(sql) > 0) {
                component.setBackground(Color.BLUE);
                component.setForeground(Color.WHITE);
            }
        }

        return component;
    }
}
