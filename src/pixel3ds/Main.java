package pixel3ds;

import javax.swing.SwingUtilities;

import pixel3ds.ui.MainWindow;
import pixel3ds.ui.Theme;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.apply();
            new MainWindow().setVisible(true);
        });
    }
}