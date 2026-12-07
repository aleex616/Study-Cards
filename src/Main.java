import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * MAIN
 *
 *  1. prova a usare lo stile grafico del sistema operativo (finestra piu' "nativa")
 *  2. crea la finestra principale
 *  3. la rende visibile
 */
public class Main {

    public static void main(String[] args) {
        // 1) Aspetto della finestra: se non e' disponibile, usiamo quello di default.
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignorata) {
            // nessun problema: Swing usera' il suo aspetto standard
        }

        // 2) La grafica Swing va creata e modificata solo nel suo thread dedicato.
        SwingUtilities.invokeLater(() -> {
            FinestraApp finestra = new FinestraApp();
            finestra.setVisible(true);
        });
    }
}
