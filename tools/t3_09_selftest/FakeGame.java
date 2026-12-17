import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** A stand-in for the game: opens a window with the game's title, then behaves as mode.txt in the JAR says. */
public class FakeGame {
    public static void main(String[] args) throws Exception {
        String mode;
        try (InputStream in = FakeGame.class.getResourceAsStream("/mode.txt")) {
            mode = new String(in.readAllBytes(), StandardCharsets.US_ASCII).trim();
        }
        SwingUtilities.invokeAndWait(() -> {
            JFrame frame = new JFrame("Educational Ludo - Team Sharks");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(420, 260);
            frame.setVisible(true);
        });
        if (mode.equals("crash")) {          // the window appears, then the program dies
            Thread.sleep(1000);
            System.exit(3);
        }
        if (mode.equals("dialog")) {         // the window appears, then an error dialog
            Thread.sleep(500);
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null,
                    "Simulated start-up error", "Error", JOptionPane.ERROR_MESSAGE));
        }
    }
}
