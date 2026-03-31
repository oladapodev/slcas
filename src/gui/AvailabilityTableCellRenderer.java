package gui;

import java.awt.Color;
import java.awt.Component;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;

public class AvailabilityTableCellRenderer extends DefaultTableCellRenderer {
    private static final Color AVAILABLE = new Color(226, 239, 218);
    private static final Color UNAVAILABLE = new Color(244, 204, 204);
    private static final Color OVERDUE = new Color(252, 229, 205);

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
            boolean hasFocus, int row, int column) {
        Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
        if (isSelected) {
            return component;
        }
        component.setBackground(Color.WHITE);
        String columnName = table.getColumnName(column);
        if (columnName.toLowerCase().contains("available")) {
            int availableCount = 0;
            if (value instanceof Number number) {
                availableCount = number.intValue();
            } else if (value != null) {
                availableCount = Integer.parseInt(String.valueOf(value));
            }
            component.setBackground(availableCount > 0 ? AVAILABLE : UNAVAILABLE);
        }
        if (columnName.equalsIgnoreCase("Status") && value != null && "OVERDUE".equals(String.valueOf(value))) {
            component.setBackground(OVERDUE);
        }
        return component;
    }
}
