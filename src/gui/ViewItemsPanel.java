package gui;

import controller.LibraryManager;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
import model.ItemType;
import model.LibraryItem;

public class ViewItemsPanel extends JPanel implements Refreshable {
    private final LibraryManager libraryManager;
    private final Consumer<String> statusConsumer;
    private final JComboBox<String> typeFilter;
    private final JTextField quickFilterField;
    private final DefaultTableModel tableModel;
    private final JTable itemsTable;
    private final JTextArea detailsArea;
    private List<LibraryItem> currentItems;

    public ViewItemsPanel(LibraryManager libraryManager, Consumer<String> statusConsumer) {
        this.libraryManager = libraryManager;
        this.statusConsumer = statusConsumer;
        this.currentItems = new ArrayList<>();

        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel filterPanel = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(4, 4, 4, 4);
        constraints.anchor = GridBagConstraints.WEST;

        constraints.gridx = 0;
        constraints.gridy = 0;
        filterPanel.add(new JLabel("Type Filter"), constraints);

        constraints.gridx = 1;
        typeFilter = new JComboBox<>(new String[] {"All", "BOOK", "MAGAZINE", "JOURNAL"});
        typeFilter.setToolTipText("Filter the catalogue by item type.");
        filterPanel.add(typeFilter, constraints);

        constraints.gridx = 2;
        filterPanel.add(new JLabel("Quick Text Filter"), constraints);

        constraints.gridx = 3;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        quickFilterField = new JTextField();
        quickFilterField.setToolTipText("Filter items as you type by title or contributor.");
        filterPanel.add(quickFilterField, constraints);

        tableModel = new DefaultTableModel(
                new String[] {"ID", "Title", "Type", "Contributor", "Year", "Available", "Total", "Reservations"},
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        itemsTable = new JTable(tableModel);
        itemsTable.setFillsViewportHeight(true);
        itemsTable.getColumnModel().getColumn(5).setCellRenderer(new AvailabilityTableCellRenderer());

        detailsArea = new JTextArea();
        detailsArea.setEditable(false);
        detailsArea.setLineWrap(true);
        detailsArea.setWrapStyleWord(true);
        detailsArea.setToolTipText("Selected item details.");

        add(filterPanel, BorderLayout.NORTH);
        add(new JScrollPane(itemsTable), BorderLayout.CENTER);
        add(createDetailsPane(), BorderLayout.EAST);

        typeFilter.addActionListener(event -> refreshView());
        quickFilterField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                refreshView();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                refreshView();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                refreshView();
            }
        });
        itemsTable.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent event) {
                if (!event.getValueIsAdjusting()) {
                    showSelectedItemDetails();
                }
            }
        });

        refreshView();
    }

    @Override
    public void refreshView() {
        List<LibraryItem> filteredItems = new ArrayList<>();
        String typeValue = String.valueOf(typeFilter.getSelectedItem());
        String quickFilter = normalize(quickFilterField.getText());
        for (LibraryItem item : libraryManager.getItems()) {
            boolean matchesType = "All".equals(typeValue) || item.getItemType() == ItemType.valueOf(typeValue);
            boolean matchesText = quickFilter.isBlank()
                    || normalize(item.getTitle()).contains(quickFilter)
                    || normalize(item.getContributor()).contains(quickFilter);
            if (matchesType && matchesText) {
                filteredItems.add(item);
            }
        }
        currentItems = filteredItems;
        tableModel.setRowCount(0);
        for (LibraryItem item : currentItems) {
            tableModel.addRow(new Object[] {
                item.getId(),
                item.getTitle(),
                item.getItemType().name(),
                item.getContributor(),
                item.getYear(),
                item.getAvailableCopies(),
                item.getTotalCopies(),
                item.getReservationCount()
            });
        }
        detailsArea.setText(currentItems.isEmpty() ? "No catalogue items match the current filter." : detailsArea.getText());
        statusConsumer.accept("View Items updated.");
    }

    private JScrollPane createDetailsPane() {
        JScrollPane scrollPane = new JScrollPane(detailsArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Item Details"));
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setPreferredSize(new java.awt.Dimension(260, 0));
        return scrollPane;
    }

    private void showSelectedItemDetails() {
        int selectedRow = itemsTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= currentItems.size()) {
            return;
        }
        LibraryItem item = currentItems.get(selectedRow);
        libraryManager.markItemViewed(item.getId());
        StringBuilder builder = new StringBuilder();
        builder.append("Title: ").append(item.getTitle()).append(System.lineSeparator())
                .append("Type: ").append(item.getItemType().name()).append(System.lineSeparator())
                .append("Contributor: ").append(item.getContributor()).append(System.lineSeparator())
                .append("Category: ").append(item.getCategory()).append(System.lineSeparator())
                .append("Year: ").append(item.getYear()).append(System.lineSeparator())
                .append("Copies: ").append(item.getAvailableCopies()).append("/")
                .append(item.getTotalCopies()).append(" available").append(System.lineSeparator())
                .append("Borrow Count: ").append(item.getBorrowCount()).append(System.lineSeparator())
                .append("Access Count: ").append(item.getAccessCount()).append(System.lineSeparator())
                .append("Queue: ").append(item.getReservationQueueSnapshot().isEmpty()
                        ? "No waitlist"
                        : String.join(", ", item.getReservationQueueSnapshot())).append(System.lineSeparator())
                .append("Notes: ").append(item.getSubtitle());
        detailsArea.setText(builder.toString());
        statusConsumer.accept("Viewing details for " + item.getTitle() + ".");
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase();
    }
}
