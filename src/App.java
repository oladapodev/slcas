import controller.ActionResult;
import controller.LibraryManager;
import gui.MainWindow;
import java.nio.file.Path;
import javax.swing.SwingUtilities;

public class App {
    public static void main(String[] args) {
        LibraryManager libraryManager = new LibraryManager(Path.of("data"));
        ActionResult<Void> initialization = libraryManager.initialize();
        SwingUtilities.invokeLater(() -> {
            MainWindow window = new MainWindow(libraryManager);
            window.publishStatus(initialization.getMessage());
            window.setVisible(true);
        });
    }
}
