package gui;

import controller.ActionResult;
import controller.LibraryManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.Timer;

public class MainWindow extends JFrame {
    private final LibraryManager libraryManager;
    private final JLabel statusBar;
    private final List<Refreshable> refreshables;

    public MainWindow(LibraryManager libraryManager) {
        this.libraryManager = libraryManager;
        this.refreshables = new ArrayList<>();

        setTitle("Smart Library Circulation & Automation System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setPreferredSize(new Dimension(1320, 820));
        setLayout(new BorderLayout());

        statusBar = new JLabel("Ready.");
        JPanel statusPanel = new JPanel(new BorderLayout());
        statusPanel.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        statusPanel.add(statusBar, BorderLayout.CENTER);

        setJMenuBar(buildMenuBar());
        add(buildToolBar(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        DashboardPanel dashboardPanel = new DashboardPanel(libraryManager, this::publishStatus, this::exportReportWithChooser);
        ViewItemsPanel viewItemsPanel = new ViewItemsPanel(libraryManager, this::publishStatus);
        BorrowPanel borrowPanel = new BorrowPanel(libraryManager, this::publishStatus, this::refreshAllPanels);
        AdminPanel adminPanel = new AdminPanel(libraryManager, this::publishStatus, this::refreshAllPanels);
        SearchSortPanel searchSortPanel = new SearchSortPanel(libraryManager, this::publishStatus, this::refreshAllPanels);

        refreshables.add(dashboardPanel);
        refreshables.add(viewItemsPanel);
        refreshables.add(borrowPanel);
        refreshables.add(adminPanel);
        refreshables.add(searchSortPanel);

        tabs.addTab("Dashboard", dashboardPanel);
        tabs.addTab("View Items", viewItemsPanel);
        tabs.addTab("Borrow / Return", borrowPanel);
        tabs.addTab("Admin", adminPanel);
        tabs.addTab("Search & Sort", searchSortPanel);

        add(tabs, BorderLayout.CENTER);
        add(statusPanel, BorderLayout.SOUTH);

        startReminderTimer();
        refreshAllPanels();
        pack();
        setLocationRelativeTo(null);
    }

    public void publishStatus(String message) {
        statusBar.setText(message);
    }

    private JMenuBar buildMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu fileMenu = new JMenu("File");
        fileMenu.setMnemonic('F');
        fileMenu.add(createMenuItem("Import Data...", KeyEvent.VK_I, InputEvent.CTRL_DOWN_MASK,
                this::importDataWithChooser));
        fileMenu.add(createMenuItem("Export Data...", KeyEvent.VK_E, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK,
                this::exportDataWithChooser));
        fileMenu.add(createMenuItem("Export Report...", KeyEvent.VK_E, InputEvent.CTRL_DOWN_MASK,
                this::exportReportWithChooser));
        fileMenu.addSeparator();
        fileMenu.add(createMenuItem("Exit", KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK, this::dispose));

        JMenu viewMenu = new JMenu("View");
        viewMenu.setMnemonic('V');
        viewMenu.add(createMenuItem("Refresh All", KeyEvent.VK_R, InputEvent.CTRL_DOWN_MASK, this::refreshAllPanels));

        JMenu helpMenu = new JMenu("Help");
        helpMenu.setMnemonic('H');
        JMenuItem aboutItem = new JMenuItem("About");
        aboutItem.addActionListener(event -> JOptionPane.showMessageDialog(
                this,
                "SLCAS\nA Swing-based Smart Library Circulation & Automation System.",
                "About SLCAS",
                JOptionPane.INFORMATION_MESSAGE
        ));
        helpMenu.add(aboutItem);

        menuBar.add(fileMenu);
        menuBar.add(viewMenu);
        menuBar.add(helpMenu);
        return menuBar;
    }

    private JToolBar buildToolBar() {
        JToolBar toolBar = new JToolBar();
        toolBar.setFloatable(false);

        JButton refreshButton = new JButton("Refresh");
        refreshButton.setToolTipText("Refresh every panel from the latest saved state.");
        refreshButton.addActionListener(event -> refreshAllPanels());

        JButton importButton = new JButton("Import");
        importButton.setToolTipText("Import library JSON data from a selected folder.");
        importButton.addActionListener(event -> importDataWithChooser());

        JButton exportButton = new JButton("Export Report");
        exportButton.setToolTipText("Export the current report to Markdown.");
        exportButton.addActionListener(event -> exportReportWithChooser());

        toolBar.add(refreshButton);
        toolBar.add(importButton);
        toolBar.add(exportButton);
        return toolBar;
    }

    private JMenuItem createMenuItem(String label, int keyCode, int modifier, Runnable action) {
        JMenuItem item = new JMenuItem(label);
        item.setAccelerator(KeyStroke.getKeyStroke(keyCode, modifier));
        item.addActionListener(event -> action.run());
        return item;
    }

    private void refreshAllPanels() {
        for (Refreshable refreshable : refreshables) {
            refreshable.refreshView();
        }
        publishStatus("All panels refreshed.");
    }

    private void startReminderTimer() {
        Timer timer = new Timer(30_000, event -> {
            int overdueCount = libraryManager.getOverdueCount();
            if (overdueCount > 0) {
                publishStatus("Reminder: " + overdueCount + " overdue loan(s) need follow-up.");
            }
        });
        timer.setInitialDelay(10_000);
        timer.start();
    }

    private void importDataWithChooser() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Import Library Data");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        int result = chooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }
        ActionResult<Void> importResult = libraryManager.importData(chooser.getSelectedFile().toPath());
        showResult(importResult.getMessage(), importResult.isSuccess());
        if (importResult.isSuccess()) {
            refreshAllPanels();
        }
    }

    private void exportDataWithChooser() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Library Data");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        int result = chooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }
        ActionResult<Void> exportResult = libraryManager.exportData(chooser.getSelectedFile().toPath());
        showResult(exportResult.getMessage(), exportResult.isSuccess());
    }

    private void exportReportWithChooser() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Report");
        chooser.setSelectedFile(new java.io.File("slcas-report.md"));
        int result = chooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path destination = chooser.getSelectedFile().toPath();
        ActionResult<Path> exportResult = libraryManager.exportReport(destination);
        showResult(exportResult.getMessage(), exportResult.isSuccess());
    }

    private void showResult(String message, boolean success) {
        publishStatus(message);
        JOptionPane.showMessageDialog(this, message, "SLCAS",
                success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }
}
