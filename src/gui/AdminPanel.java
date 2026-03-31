package gui;

import controller.ActionResult;
import controller.LibraryManager;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import model.Book;
import model.ItemType;
import model.Journal;
import model.LibraryItem;
import model.Magazine;
import model.UserAccount;
import model.UserRole;

public class AdminPanel extends JPanel implements Refreshable {
    private final LibraryManager libraryManager;
    private final Consumer<String> statusConsumer;
    private final Runnable refreshAllAction;
    private final DefaultTableModel itemTableModel;
    private final JTable itemTable;
    private final JComboBox<ItemType> itemTypeCombo;
    private final JTextField itemIdField;
    private final JTextField itemTitleField;
    private final JTextField contributorField;
    private final JTextField itemYearField;
    private final JTextField itemCategoryField;
    private final JTextField itemCopiesField;
    private final JLabel contributorLabel;
    private final CardLayout itemCardLayout;
    private final JPanel itemCardPanel;
    private final JTextField bookIsbnField;
    private final JTextField bookGenreField;
    private final JTextField magazineIssueField;
    private final JTextField magazineMonthField;
    private final JTextField journalVolumeField;
    private final JTextField journalIssueField;
    private final JTextField journalDoiField;
    private final DefaultTableModel userTableModel;
    private final JTable userTable;
    private final JTextField userIdField;
    private final JTextField userNameField;
    private final JTextField userEmailField;
    private final JComboBox<UserRole> userRoleCombo;

    public AdminPanel(LibraryManager libraryManager, Consumer<String> statusConsumer, Runnable refreshAllAction) {
        this.libraryManager = libraryManager;
        this.statusConsumer = statusConsumer;
        this.refreshAllAction = refreshAllAction;

        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton undoButton = new JButton("Undo Last Admin Action");
        undoButton.setMnemonic('U');
        undoButton.setToolTipText("Undo the last add, edit, or delete operation.");
        undoButton.addActionListener(event -> undoLastAction());
        add(undoButton, BorderLayout.NORTH);

        itemTypeCombo = new JComboBox<>(ItemType.values());
        itemIdField = new JTextField();
        itemTitleField = new JTextField();
        contributorField = new JTextField();
        itemYearField = new JTextField();
        itemCategoryField = new JTextField();
        itemCopiesField = new JTextField();
        contributorLabel = new JLabel("Author");
        itemCardLayout = new CardLayout();
        itemCardPanel = new JPanel(itemCardLayout);
        bookIsbnField = new JTextField();
        bookGenreField = new JTextField();
        magazineIssueField = new JTextField();
        magazineMonthField = new JTextField();
        journalVolumeField = new JTextField();
        journalIssueField = new JTextField();
        journalDoiField = new JTextField();

        userIdField = new JTextField();
        userNameField = new JTextField();
        userEmailField = new JTextField();
        userRoleCombo = new JComboBox<>(UserRole.values());

        itemTableModel = nonEditableModel("ID", "Title", "Type", "Contributor", "Year", "Available", "Total");
        itemTable = new JTable(itemTableModel);
        itemTable.getColumnModel().getColumn(5).setCellRenderer(new AvailabilityTableCellRenderer());
        itemTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                populateSelectedItem();
            }
        });

        userTableModel = nonEditableModel("ID", "Name", "Email", "Role", "Active Loans");
        userTable = new JTable(userTableModel);
        userTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                populateSelectedUser();
            }
        });

        buildSubtypeCards();

        JTabbedPane adminTabs = new JTabbedPane();
        adminTabs.addTab("Item Admin", buildItemAdminPanel());
        adminTabs.addTab("User Admin", buildUserAdminPanel());
        add(adminTabs, BorderLayout.CENTER);

        itemTypeCombo.addActionListener(event -> {
            updateItemSubtypeUi();
            if (itemTable.getSelectedRow() < 0) {
                itemIdField.setText(libraryManager.nextItemId((ItemType) itemTypeCombo.getSelectedItem()));
            }
        });

        refreshView();
    }

    @Override
    public void refreshView() {
        refreshItemTable();
        refreshUserTable();
        if (itemIdField.getText().isBlank()) {
            clearItemForm();
        }
        if (userIdField.getText().isBlank()) {
            clearUserForm();
        }
    }

    private JPanel buildItemAdminPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.add(buildItemFormPanel(), BorderLayout.WEST);
        panel.add(new JScrollPane(itemTable), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildUserAdminPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.add(buildUserFormPanel(), BorderLayout.WEST);
        panel.add(new JScrollPane(userTable), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildItemFormPanel() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBorder(BorderFactory.createTitledBorder("Manage Library Items"));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(4, 4, 4, 4);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1.0;

        int row = 0;
        addField(form, constraints, row++, "Item Type", itemTypeCombo);
        itemIdField.setEditable(false);
        itemIdField.setToolTipText("Item IDs are generated automatically.");
        addField(form, constraints, row++, "Item ID", itemIdField);
        addField(form, constraints, row++, "Title", itemTitleField);
        addField(form, constraints, row++, contributorLabel, contributorField);
        addField(form, constraints, row++, "Year", itemYearField);
        addField(form, constraints, row++, "Category", itemCategoryField);
        addField(form, constraints, row++, "Total Copies", itemCopiesField);

        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.gridwidth = 2;
        itemCardPanel.setBorder(BorderFactory.createTitledBorder("Type-Specific Fields"));
        form.add(itemCardPanel, constraints);

        JPanel buttonRow = new JPanel();
        JButton newButton = new JButton("New");
        newButton.setToolTipText("Clear the form and prepare a new item entry.");
        newButton.addActionListener(event -> clearItemForm());

        JButton saveButton = new JButton("Add / Update");
        saveButton.setToolTipText("Save a new item or update the selected one.");
        saveButton.addActionListener(event -> saveItem());

        JButton deleteButton = new JButton("Delete Selected");
        deleteButton.setToolTipText("Delete the selected item if it has no active loans.");
        deleteButton.addActionListener(event -> deleteSelectedItem());

        buttonRow.add(newButton);
        buttonRow.add(saveButton);
        buttonRow.add(deleteButton);

        wrapper.add(form, BorderLayout.CENTER);
        wrapper.add(buttonRow, BorderLayout.SOUTH);
        wrapper.setPreferredSize(new java.awt.Dimension(360, 0));
        return wrapper;
    }

    private JPanel buildUserFormPanel() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBorder(BorderFactory.createTitledBorder("Manage Users"));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(4, 4, 4, 4);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1.0;

        int row = 0;
        userIdField.setEditable(false);
        userIdField.setToolTipText("User IDs are generated automatically.");
        addField(form, constraints, row++, "User ID", userIdField);
        addField(form, constraints, row++, "Name", userNameField);
        addField(form, constraints, row++, "Email", userEmailField);
        addField(form, constraints, row++, "Role", userRoleCombo);

        JPanel buttonRow = new JPanel();
        JButton newButton = new JButton("New");
        newButton.addActionListener(event -> clearUserForm());
        JButton saveButton = new JButton("Add / Update");
        saveButton.addActionListener(event -> saveUser());
        JButton deleteButton = new JButton("Delete Selected");
        deleteButton.addActionListener(event -> deleteSelectedUser());
        buttonRow.add(newButton);
        buttonRow.add(saveButton);
        buttonRow.add(deleteButton);

        wrapper.add(form, BorderLayout.CENTER);
        wrapper.add(buttonRow, BorderLayout.SOUTH);
        wrapper.setPreferredSize(new java.awt.Dimension(320, 0));
        return wrapper;
    }

    private void buildSubtypeCards() {
        itemCardPanel.add(buildStackedCard(new String[] {"ISBN", "Genre"}, new JTextField[] {bookIsbnField, bookGenreField}),
                ItemType.BOOK.name());
        itemCardPanel.add(buildStackedCard(new String[] {"Issue Number", "Month"},
                        new JTextField[] {magazineIssueField, magazineMonthField}),
                ItemType.MAGAZINE.name());
        itemCardPanel.add(buildStackedCard(new String[] {"Volume", "Issue Number", "DOI"},
                        new JTextField[] {journalVolumeField, journalIssueField, journalDoiField}),
                ItemType.JOURNAL.name());
    }

    private JPanel buildStackedCard(String[] labels, JTextField[] fields) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        for (int index = 0; index < labels.length; index++) {
            JPanel row = new JPanel(new BorderLayout(6, 6));
            row.add(new JLabel(labels[index]), BorderLayout.NORTH);
            row.add(fields[index], BorderLayout.CENTER);
            panel.add(row);
        }
        return panel;
    }

    private void updateItemSubtypeUi() {
        ItemType itemType = (ItemType) itemTypeCombo.getSelectedItem();
        if (itemType == null) {
            return;
        }
        contributorLabel.setText(itemType == ItemType.MAGAZINE ? "Publisher" : "Author");
        itemCardLayout.show(itemCardPanel, itemType.name());
        revalidate();
        repaint();
    }

    private void refreshItemTable() {
        itemTableModel.setRowCount(0);
        for (LibraryItem item : libraryManager.getItems()) {
            itemTableModel.addRow(new Object[] {
                item.getId(),
                item.getTitle(),
                item.getItemType().name(),
                item.getContributor(),
                item.getYear(),
                item.getAvailableCopies(),
                item.getTotalCopies()
            });
        }
    }

    private void refreshUserTable() {
        userTableModel.setRowCount(0);
        for (UserAccount user : libraryManager.getUsers()) {
            userTableModel.addRow(new Object[] {
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name(),
                user.getActiveLoanRecordIds().size()
            });
        }
    }

    private void populateSelectedItem() {
        int selectedRow = itemTable.getSelectedRow();
        if (selectedRow < 0) {
            return;
        }
        String itemId = String.valueOf(itemTableModel.getValueAt(selectedRow, 0));
        LibraryItem item = libraryManager.findItemById(itemId);
        if (item == null) {
            return;
        }
        itemTypeCombo.setSelectedItem(item.getItemType());
        updateItemSubtypeUi();
        itemIdField.setText(item.getId());
        itemTitleField.setText(item.getTitle());
        contributorField.setText(item.getContributor());
        itemYearField.setText(String.valueOf(item.getYear()));
        itemCategoryField.setText(item.getCategory());
        itemCopiesField.setText(String.valueOf(item.getTotalCopies()));
        clearSubtypeFields();
        if (item instanceof Book book) {
            bookIsbnField.setText(book.getIsbn());
            bookGenreField.setText(book.getGenre());
        } else if (item instanceof Magazine magazine) {
            magazineIssueField.setText(magazine.getIssueNumber());
            magazineMonthField.setText(magazine.getMonth());
        } else if (item instanceof Journal journal) {
            journalVolumeField.setText(journal.getVolume());
            journalIssueField.setText(journal.getIssueNumber());
            journalDoiField.setText(journal.getDoi());
        }
    }

    private void populateSelectedUser() {
        int selectedRow = userTable.getSelectedRow();
        if (selectedRow < 0) {
            return;
        }
        String userId = String.valueOf(userTableModel.getValueAt(selectedRow, 0));
        UserAccount user = libraryManager.findUserById(userId);
        if (user == null) {
            return;
        }
        userIdField.setText(user.getId());
        userNameField.setText(user.getName());
        userEmailField.setText(user.getEmail());
        userRoleCombo.setSelectedItem(user.getRole());
    }

    private void saveItem() {
        try {
            ItemType itemType = (ItemType) itemTypeCombo.getSelectedItem();
            Map<String, String> specifics = buildSpecificFields(itemType);
            if (itemType == ItemType.MAGAZINE) {
                specifics.put("publisher", contributorField.getText().trim());
            }
            LibraryItem item = libraryManager.buildItem(
                    itemType,
                    itemIdField.getText().trim(),
                    itemTitleField.getText().trim(),
                    contributorField.getText().trim(),
                    Integer.parseInt(itemYearField.getText().trim()),
                    itemCategoryField.getText().trim(),
                    Integer.parseInt(itemCopiesField.getText().trim()),
                    specifics
            );
            ActionResult<LibraryItem> result = libraryManager.findItemById(item.getId()) == null
                    ? libraryManager.addItem(item)
                    : libraryManager.updateItem(item);
            showActionResult(result.getMessage(), result.isSuccess());
            if (result.isSuccess()) {
                clearItemForm();
                refreshAllAction.run();
            }
        } catch (NumberFormatException exception) {
            JOptionPane.showMessageDialog(this, "Year and total copies must be valid numbers.",
                    "Item Validation", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void deleteSelectedItem() {
        String itemId = itemIdField.getText().trim();
        if (itemId.isBlank()) {
            JOptionPane.showMessageDialog(this, "Select an item first.", "Delete Item", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete item " + itemId + "?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        ActionResult<LibraryItem> result = libraryManager.deleteItem(itemId);
        showActionResult(result.getMessage(), result.isSuccess());
        if (result.isSuccess()) {
            clearItemForm();
            refreshAllAction.run();
        }
    }

    private void saveUser() {
        UserAccount user = libraryManager.buildUser(
                userIdField.getText().trim(),
                userNameField.getText().trim(),
                userEmailField.getText().trim(),
                (UserRole) userRoleCombo.getSelectedItem()
        );
        ActionResult<UserAccount> result = libraryManager.findUserById(user.getId()) == null
                ? libraryManager.addUser(user)
                : libraryManager.updateUser(user);
        showActionResult(result.getMessage(), result.isSuccess());
        if (result.isSuccess()) {
            clearUserForm();
            refreshAllAction.run();
        }
    }

    private void deleteSelectedUser() {
        String userId = userIdField.getText().trim();
        if (userId.isBlank()) {
            JOptionPane.showMessageDialog(this, "Select a user first.", "Delete User", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete user " + userId + "?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        ActionResult<UserAccount> result = libraryManager.deleteUser(userId);
        showActionResult(result.getMessage(), result.isSuccess());
        if (result.isSuccess()) {
            clearUserForm();
            refreshAllAction.run();
        }
    }

    private void undoLastAction() {
        ActionResult<Void> result = libraryManager.undoLastAdminAction();
        showActionResult(result.getMessage(), result.isSuccess());
        if (result.isSuccess()) {
            refreshAllAction.run();
        }
    }

    private Map<String, String> buildSpecificFields(ItemType itemType) {
        Map<String, String> specifics = new HashMap<>();
        if (itemType == ItemType.BOOK) {
            specifics.put("isbn", bookIsbnField.getText().trim());
            specifics.put("genre", bookGenreField.getText().trim());
        } else if (itemType == ItemType.MAGAZINE) {
            specifics.put("issueNumber", magazineIssueField.getText().trim());
            specifics.put("month", magazineMonthField.getText().trim());
        } else if (itemType == ItemType.JOURNAL) {
            specifics.put("volume", journalVolumeField.getText().trim());
            specifics.put("issueNumber", journalIssueField.getText().trim());
            specifics.put("doi", journalDoiField.getText().trim());
        }
        return specifics;
    }

    private void clearItemForm() {
        itemTable.clearSelection();
        itemTypeCombo.setSelectedItem(ItemType.BOOK);
        updateItemSubtypeUi();
        itemIdField.setText(libraryManager.nextItemId(ItemType.BOOK));
        itemTitleField.setText("");
        contributorField.setText("");
        itemYearField.setText("");
        itemCategoryField.setText("");
        itemCopiesField.setText("1");
        clearSubtypeFields();
    }

    private void clearUserForm() {
        userTable.clearSelection();
        userIdField.setText(libraryManager.nextUserId());
        userNameField.setText("");
        userEmailField.setText("");
        userRoleCombo.setSelectedItem(UserRole.STUDENT);
    }

    private void clearSubtypeFields() {
        bookIsbnField.setText("");
        bookGenreField.setText("");
        magazineIssueField.setText("");
        magazineMonthField.setText("");
        journalVolumeField.setText("");
        journalIssueField.setText("");
        journalDoiField.setText("");
    }

    private void addField(JPanel panel, GridBagConstraints constraints, int row, String labelText, java.awt.Component field) {
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.weightx = 0;
        panel.add(new JLabel(labelText), constraints);
        constraints.gridx = 1;
        constraints.weightx = 1.0;
        panel.add(field, constraints);
    }

    private void addField(JPanel panel, GridBagConstraints constraints, int row, JLabel label, java.awt.Component field) {
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.weightx = 0;
        panel.add(label, constraints);
        constraints.gridx = 1;
        constraints.weightx = 1.0;
        panel.add(field, constraints);
    }

    private DefaultTableModel nonEditableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private void showActionResult(String message, boolean success) {
        statusConsumer.accept(message);
        JOptionPane.showMessageDialog(this, message, "Admin", success
                ? JOptionPane.INFORMATION_MESSAGE
                : JOptionPane.ERROR_MESSAGE);
    }
}
