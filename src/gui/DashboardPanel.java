package gui;

import controller.DashboardSummary;
import controller.LibraryManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableModel;
import model.LibraryItem;
import model.UserAccount;

public class DashboardPanel extends JPanel implements Refreshable {
    private final LibraryManager libraryManager;
    private final Consumer<String> statusConsumer;
    private final Runnable exportReportAction;
    private final JLabel totalTitlesLabel;
    private final JLabel totalCopiesLabel;
    private final JLabel availableCopiesLabel;
    private final JLabel usersLabel;
    private final JLabel activeLoansLabel;
    private final JLabel overdueLabel;
    private final DefaultTableModel mostBorrowedModel;
    private final DefaultTableModel overdueUsersModel;
    private final DefaultTableModel mostAccessedModel;
    private final JTextArea categoryArea;

    public DashboardPanel(LibraryManager libraryManager, Consumer<String> statusConsumer, Runnable exportReportAction) {
        this.libraryManager = libraryManager;
        this.statusConsumer = statusConsumer;
        this.exportReportAction = exportReportAction;
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        totalTitlesLabel = buildSummaryLabel();
        totalCopiesLabel = buildSummaryLabel();
        availableCopiesLabel = buildSummaryLabel();
        usersLabel = buildSummaryLabel();
        activeLoansLabel = buildSummaryLabel();
        overdueLabel = buildSummaryLabel();

        JPanel summaryPanel = new JPanel(new GridLayout(2, 3, 10, 10));
        summaryPanel.add(createSummaryCard("Titles", totalTitlesLabel));
        summaryPanel.add(createSummaryCard("Total Copies", totalCopiesLabel));
        summaryPanel.add(createSummaryCard("Available", availableCopiesLabel));
        summaryPanel.add(createSummaryCard("Users", usersLabel));
        summaryPanel.add(createSummaryCard("Active Loans", activeLoansLabel));
        summaryPanel.add(createSummaryCard("Overdue", overdueLabel));

        JButton exportButton = new JButton("Export Report");
        exportButton.setMnemonic('E');
        exportButton.setToolTipText("Export the current library report as a Markdown file.");
        exportButton.addActionListener(event -> exportReportAction.run());

        JPanel northPanel = new JPanel(new BorderLayout(12, 12));
        northPanel.add(summaryPanel, BorderLayout.CENTER);
        northPanel.add(exportButton, BorderLayout.EAST);

        mostBorrowedModel = nonEditableModel("Title", "Type", "Borrows");
        overdueUsersModel = nonEditableModel("Name", "Email", "Role");
        mostAccessedModel = nonEditableModel("Title", "Accesses", "Available");

        JTable mostBorrowedTable = new JTable(mostBorrowedModel);
        JTable overdueUsersTable = new JTable(overdueUsersModel);
        JTable mostAccessedTable = new JTable(mostAccessedModel);
        mostAccessedTable.getColumnModel().getColumn(2).setCellRenderer(new AvailabilityTableCellRenderer());

        categoryArea = new JTextArea();
        categoryArea.setEditable(false);
        categoryArea.setLineWrap(true);
        categoryArea.setWrapStyleWord(true);
        categoryArea.setToolTipText("Recursive category-count report.");

        JPanel categoryPanel = new JPanel();
        categoryPanel.setLayout(new BoxLayout(categoryPanel, BoxLayout.Y_AXIS));
        categoryPanel.add(new JLabel("Category Distribution"));
        categoryPanel.add(new JScrollPane(categoryArea));

        JPanel centerPanel = new JPanel(new GridLayout(1, 3, 12, 12));
        centerPanel.add(createTitledSection("Most Borrowed Items", new JScrollPane(mostBorrowedTable)));
        centerPanel.add(createTitledSection("Users With Overdue Items", new JScrollPane(overdueUsersTable)));

        JPanel rightPanel = new JPanel(new GridLayout(2, 1, 12, 12));
        rightPanel.add(createTitledSection("Most Accessed Items", new JScrollPane(mostAccessedTable)));
        rightPanel.add(createTitledSection("Category Distribution", new JScrollPane(categoryArea)));
        centerPanel.add(rightPanel);

        add(northPanel, BorderLayout.NORTH);
        add(centerPanel, BorderLayout.CENTER);

        refreshView();
    }

    @Override
    public void refreshView() {
        DashboardSummary summary = libraryManager.getDashboardSummary();
        totalTitlesLabel.setText(String.valueOf(summary.getTotalTitles()));
        totalCopiesLabel.setText(String.valueOf(summary.getTotalCopies()));
        availableCopiesLabel.setText(String.valueOf(summary.getAvailableCopies()));
        usersLabel.setText(String.valueOf(summary.getRegisteredUsers()));
        activeLoansLabel.setText(String.valueOf(summary.getActiveLoans()));
        overdueLabel.setText(String.valueOf(summary.getOverdueLoans()));

        mostBorrowedModel.setRowCount(0);
        for (LibraryItem item : libraryManager.getMostBorrowedItems(5)) {
            mostBorrowedModel.addRow(new Object[] {
                item.getTitle(),
                item.getItemType().name(),
                item.getBorrowCount()
            });
        }

        overdueUsersModel.setRowCount(0);
        for (UserAccount user : libraryManager.getUsersWithOverdueItems()) {
            overdueUsersModel.addRow(new Object[] {
                user.getName(),
                user.getEmail(),
                user.getRole().name()
            });
        }

        mostAccessedModel.setRowCount(0);
        for (LibraryItem item : libraryManager.getMostAccessedItems()) {
            mostAccessedModel.addRow(new Object[] {
                item.getTitle(),
                item.getAccessCount(),
                item.getAvailableCopies()
            });
        }

        StringBuilder builder = new StringBuilder();
        for (Map.Entry<String, Integer> entry : libraryManager.getCategoryDistribution().entrySet()) {
            builder.append(entry.getKey())
                    .append(": ")
                    .append(entry.getValue())
                    .append(System.lineSeparator());
        }
        categoryArea.setText(builder.toString().trim());
        statusConsumer.accept("Dashboard refreshed.");
    }

    private JLabel buildSummaryLabel() {
        JLabel label = new JLabel("0");
        label.setFont(label.getFont().deriveFont(24f));
        return label;
    }

    private JPanel createSummaryCard(String title, JLabel valueLabel) {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEtchedBorder(),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)
        ));
        panel.add(new JLabel(title), BorderLayout.NORTH);
        panel.add(valueLabel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createTitledSection(String title, JScrollPane content) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(title));
        content.setPreferredSize(new Dimension(250, 220));
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private DefaultTableModel nonEditableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}
