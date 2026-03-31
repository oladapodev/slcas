package gui;

import controller.ActionResult;
import controller.LibraryManager;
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
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableModel;
import model.BorrowRecord;
import model.LibraryItem;
import model.UserAccount;

public class BorrowPanel extends JPanel implements Refreshable {
    private final LibraryManager libraryManager;
    private final Consumer<String> statusConsumer;
    private final Runnable refreshAllAction;
    private final JComboBox<UserAccount> userComboBox;
    private final DefaultTableModel itemsModel;
    private final DefaultTableModel activeLoansModel;
    private final JTable itemsTable;
    private final JTable activeLoansTable;
    private final JTextArea queueArea;
    private List<LibraryItem> currentItems;
    private List<BorrowRecord> activeRecords;

    public BorrowPanel(LibraryManager libraryManager, Consumer<String> statusConsumer, Runnable refreshAllAction) {
        this.libraryManager = libraryManager;
        this.statusConsumer = statusConsumer;
        this.refreshAllAction = refreshAllAction;

        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel controlsPanel = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(4, 4, 4, 4);
        constraints.anchor = GridBagConstraints.WEST;

        constraints.gridx = 0;
        constraints.gridy = 0;
        controlsPanel.add(new JLabel("Borrower"), constraints);

        constraints.gridx = 1;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        userComboBox = new JComboBox<>();
        userComboBox.setToolTipText("Select the user account for the circulation action.");
        controlsPanel.add(userComboBox, constraints);

        JButton borrowButton = new JButton("Borrow Selected");
        borrowButton.setMnemonic('B');
        borrowButton.setToolTipText("Borrow the selected catalogue item for the chosen user.");
        borrowButton.addActionListener(event -> borrowSelectedItem());

        JButton reserveButton = new JButton("Reserve Selected");
        reserveButton.setMnemonic('S');
        reserveButton.setToolTipText("Add the chosen user to the selected item's reservation queue.");
        reserveButton.addActionListener(event -> reserveSelectedItem());

        JButton returnButton = new JButton("Return Selected Loan");
        returnButton.setMnemonic('R');
        returnButton.setToolTipText("Return the selected active loan record.");
        returnButton.addActionListener(event -> returnSelectedRecord());

        JButton refreshButton = new JButton("Refresh");
        refreshButton.setMnemonic('F');
        refreshButton.addActionListener(event -> refreshAllAction.run());

        constraints.gridx = 2;
        constraints.weightx = 0;
        constraints.fill = GridBagConstraints.NONE;
        controlsPanel.add(borrowButton, constraints);
        constraints.gridx = 3;
        controlsPanel.add(reserveButton, constraints);
        constraints.gridx = 4;
        controlsPanel.add(returnButton, constraints);
        constraints.gridx = 5;
        controlsPanel.add(refreshButton, constraints);

        itemsModel = nonEditableModel("ID", "Title", "Type", "Available", "Queue");
        activeLoansModel = nonEditableModel("Record", "User", "Item", "Due Date", "Status");

        itemsTable = new JTable(itemsModel);
        itemsTable.setFillsViewportHeight(true);
        itemsTable.getColumnModel().getColumn(3).setCellRenderer(new AvailabilityTableCellRenderer());
        itemsTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                updateQueueDisplay();
            }
        });

        activeLoansTable = new JTable(activeLoansModel);
        activeLoansTable.setFillsViewportHeight(true);
        activeLoansTable.getColumnModel().getColumn(4).setCellRenderer(new AvailabilityTableCellRenderer());

        queueArea = new JTextArea();
        queueArea.setEditable(false);
        queueArea.setLineWrap(true);
        queueArea.setWrapStyleWord(true);
        queueArea.setBorder(BorderFactory.createTitledBorder("Reservation Queue"));

        JScrollPane itemsScrollPane = new JScrollPane(itemsTable);
        itemsScrollPane.setBorder(BorderFactory.createTitledBorder("Catalogue Availability"));
        JScrollPane activeLoansScrollPane = new JScrollPane(activeLoansTable);
        activeLoansScrollPane.setBorder(BorderFactory.createTitledBorder("Active Loans"));

        JPanel topPanel = new JPanel(new BorderLayout(12, 12));
        topPanel.add(itemsScrollPane, BorderLayout.CENTER);
        topPanel.add(new JScrollPane(queueArea), BorderLayout.EAST);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, topPanel, activeLoansScrollPane);
        splitPane.setResizeWeight(0.55);

        add(controlsPanel, BorderLayout.NORTH);
        add(splitPane, BorderLayout.CENTER);

        refreshView();
    }

    @Override
    public void refreshView() {
        userComboBox.removeAllItems();
        for (UserAccount user : libraryManager.getUsers()) {
            userComboBox.addItem(user);
        }

        currentItems = libraryManager.getItems();
        itemsModel.setRowCount(0);
        for (LibraryItem item : currentItems) {
            itemsModel.addRow(new Object[] {
                item.getId(),
                item.getTitle(),
                item.getItemType().name(),
                item.getAvailableCopies(),
                item.getReservationCount()
            });
        }

        activeRecords = libraryManager.getActiveTransactions();
        activeLoansModel.setRowCount(0);
        for (BorrowRecord record : activeRecords) {
            UserAccount user = libraryManager.findUserById(record.getUserId());
            LibraryItem item = libraryManager.findItemById(record.getItemId());
            activeLoansModel.addRow(new Object[] {
                record.getRecordId(),
                user == null ? record.getUserId() : user.getName(),
                item == null ? record.getItemId() : item.getTitle(),
                record.getDueDate(),
                record.getStatus().name()
            });
        }

        updateQueueDisplay();
    }

    private void borrowSelectedItem() {
        UserAccount user = (UserAccount) userComboBox.getSelectedItem();
        int selectedRow = itemsTable.getSelectedRow();
        if (user == null || selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Select a borrower and a catalogue item first.",
                    "Borrow Item", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String itemId = String.valueOf(itemsModel.getValueAt(selectedRow, 0));
        ActionResult<BorrowRecord> result = libraryManager.borrowItem(user.getId(), itemId);
        showResult(result.getMessage(), result.isSuccess() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
        if (result.isSuccess()) {
            refreshAllAction.run();
        }
    }

    private void reserveSelectedItem() {
        UserAccount user = (UserAccount) userComboBox.getSelectedItem();
        int selectedRow = itemsTable.getSelectedRow();
        if (user == null || selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Select a borrower and an unavailable item first.",
                    "Reserve Item", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String itemId = String.valueOf(itemsModel.getValueAt(selectedRow, 0));
        ActionResult<LibraryItem> result = libraryManager.reserveItem(user.getId(), itemId);
        showResult(result.getMessage(), result.isSuccess() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
        if (result.isSuccess()) {
            refreshAllAction.run();
        }
    }

    private void returnSelectedRecord() {
        int selectedRow = activeLoansTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Select an active loan record to return first.",
                    "Return Item", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String recordId = String.valueOf(activeLoansModel.getValueAt(selectedRow, 0));
        ActionResult<BorrowRecord> result = libraryManager.returnItem(recordId);
        showResult(result.getMessage(), result.isSuccess() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
        if (result.isSuccess()) {
            refreshAllAction.run();
        }
    }

    private void updateQueueDisplay() {
        int selectedRow = itemsTable.getSelectedRow();
        if (selectedRow < 0) {
            queueArea.setText("Select an item to view its reservation queue.");
            return;
        }
        String itemId = String.valueOf(itemsModel.getValueAt(selectedRow, 0));
        LibraryItem item = libraryManager.findItemById(itemId);
        if (item == null || item.getReservationQueueSnapshot().isEmpty()) {
            queueArea.setText("No users are currently waiting for this item.");
            return;
        }
        StringBuilder builder = new StringBuilder();
        builder.append("Queue for ").append(item.getTitle()).append(System.lineSeparator()).append(System.lineSeparator());
        int position = 1;
        for (String userId : item.getReservationQueueSnapshot()) {
            UserAccount queuedUser = libraryManager.findUserById(userId);
            builder.append(position++)
                    .append(". ")
                    .append(queuedUser == null ? userId : queuedUser.getName())
                    .append(System.lineSeparator());
        }
        queueArea.setText(builder.toString());
    }

    private DefaultTableModel nonEditableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private void showResult(String message, int messageType) {
        statusConsumer.accept(message);
        JOptionPane.showMessageDialog(this, message, "Circulation", messageType);
    }
}
