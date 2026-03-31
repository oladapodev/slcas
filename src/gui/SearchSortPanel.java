package gui;

import controller.ActionResult;
import controller.LibraryManager;
import controller.SearchResult;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import model.LibraryItem;
import model.SearchField;
import model.SearchMode;
import model.SortAlgorithm;
import model.SortField;

public class SearchSortPanel extends JPanel implements Refreshable {
    private final LibraryManager libraryManager;
    private final Consumer<String> statusConsumer;
    private final Runnable refreshAllAction;
    private final JTextField queryField;
    private final JComboBox<SearchField> searchFieldCombo;
    private final JComboBox<SearchMode> searchModeCombo;
    private final JComboBox<SortField> sortFieldCombo;
    private final JComboBox<SortAlgorithm> sortAlgorithmCombo;
    private final JLabel infoLabel;
    private final DefaultTableModel resultsModel;

    public SearchSortPanel(LibraryManager libraryManager, Consumer<String> statusConsumer, Runnable refreshAllAction) {
        this.libraryManager = libraryManager;
        this.statusConsumer = statusConsumer;
        this.refreshAllAction = refreshAllAction;

        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel controls = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(4, 4, 4, 4);
        constraints.fill = GridBagConstraints.HORIZONTAL;

        queryField = new JTextField();
        queryField.setToolTipText("Search titles, authors, or types.");
        searchFieldCombo = new JComboBox<>(SearchField.values());
        searchModeCombo = new JComboBox<>(SearchMode.values());
        sortFieldCombo = new JComboBox<>(SortField.values());
        sortAlgorithmCombo = new JComboBox<>(SortAlgorithm.values());

        int row = 0;
        addControl(controls, constraints, row, 0, "Query", queryField);
        addControl(controls, constraints, row, 2, "Search Field", searchFieldCombo);
        addControl(controls, constraints, row, 4, "Search Mode", searchModeCombo);
        row++;
        addControl(controls, constraints, row, 0, "Sort Field", sortFieldCombo);
        addControl(controls, constraints, row, 2, "Algorithm", sortAlgorithmCombo);

        JButton searchButton = new JButton("Search");
        searchButton.setMnemonic('S');
        searchButton.addActionListener(event -> runSearch());
        JButton sortButton = new JButton("Sort Catalogue");
        sortButton.setMnemonic('O');
        sortButton.addActionListener(event -> runSort());
        JButton showAllButton = new JButton("Show Full Catalogue");
        showAllButton.addActionListener(event -> showItems(libraryManager.getItems()));

        constraints.gridx = 4;
        constraints.gridy = row;
        constraints.weightx = 0;
        controls.add(searchButton, constraints);
        constraints.gridx = 5;
        controls.add(sortButton, constraints);
        constraints.gridx = 6;
        controls.add(showAllButton, constraints);

        infoLabel = new JLabel("Use sorting before binary search by title or author.");

        resultsModel = new DefaultTableModel(
                new String[] {"ID", "Title", "Type", "Contributor", "Year", "Available"},
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable resultsTable = new JTable(resultsModel);
        resultsTable.getColumnModel().getColumn(5).setCellRenderer(new AvailabilityTableCellRenderer());

        add(controls, BorderLayout.NORTH);
        add(new JScrollPane(resultsTable), BorderLayout.CENTER);
        add(infoLabel, BorderLayout.SOUTH);

        refreshView();
    }

    @Override
    public void refreshView() {
        sortFieldCombo.setSelectedItem(libraryManager.getCurrentSortField());
        sortAlgorithmCombo.setSelectedItem(libraryManager.getCurrentSortAlgorithm());
        showItems(libraryManager.getItems());
    }

    private void runSearch() {
        SearchResult result = libraryManager.searchItems(
                queryField.getText(),
                (SearchField) searchFieldCombo.getSelectedItem(),
                (SearchMode) searchModeCombo.getSelectedItem()
        );
        if (result.isSuccess()) {
            showItems(result.getPayload());
            String message = result.getMessage() + " " + result.getPayload().size() + " item(s) found.";
            infoLabel.setText(message);
            statusConsumer.accept(message);
        } else {
            infoLabel.setText(result.getMessage());
            statusConsumer.accept(result.getMessage());
            JOptionPane.showMessageDialog(this, result.getMessage(), "Search", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void runSort() {
        ActionResult<List<LibraryItem>> result = libraryManager.sortItems(
                (SortField) sortFieldCombo.getSelectedItem(),
                (SortAlgorithm) sortAlgorithmCombo.getSelectedItem()
        );
        statusConsumer.accept(result.getMessage());
        infoLabel.setText(result.getMessage());
        if (!result.isSuccess()) {
            JOptionPane.showMessageDialog(this, result.getMessage(), "Sort", JOptionPane.ERROR_MESSAGE);
            return;
        }
        showItems(result.getPayload());
        refreshAllAction.run();
    }

    private void showItems(List<LibraryItem> items) {
        resultsModel.setRowCount(0);
        for (LibraryItem item : items) {
            resultsModel.addRow(new Object[] {
                item.getId(),
                item.getTitle(),
                item.getItemType().name(),
                item.getContributor(),
                item.getYear(),
                item.getAvailableCopies()
            });
        }
    }

    private void addControl(JPanel panel, GridBagConstraints constraints, int row, int column,
            String label, java.awt.Component component) {
        constraints.gridx = column;
        constraints.gridy = row;
        constraints.weightx = 0;
        panel.add(new JLabel(label), constraints);
        constraints.gridx = column + 1;
        constraints.weightx = 1.0;
        panel.add(component, constraints);
    }
}
