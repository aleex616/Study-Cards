import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextPane;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * FINESTRAAPP - La finestra grafica del programma (Java Swing).
 *
 * Si occupa di:
 *  - far scrivere l'argomento e scegliere il numero di carte
 *  - chiedere le flashcard a ServizioLLM (in un thread separato)
 *  - mostrare la carta e gestire il click per girarla
 *  - registrare Giusta / Sbagliata e far ripartire un giro con gli errori
 *
 * La finestra non sa come si chiama l'API: usa solo ServizioLLM.
 */
public class FinestraApp extends JFrame {

    /** Oggetto che parla con Google AI Studio (Gemini). */
    private final ServizioLLM servizio = new ServizioLLM();

    // ---------- COMPONENTI GRAFICI ----------

    private final JTextField campoArgomento = new JTextField("Programmazione Orientata agli Oggetti", 22);
    private final JSpinner campoNumero = new JSpinner(new SpinnerNumberModel(20, 5, 40, 1));
    private final JButton bottoneGenera = new JButton("Genera Flashcard");
    private final JButton bottoneGiusta = new JButton("Giusta");
    private final JButton bottoneSbagliata = new JButton("Sbagliata");

    private final JTextPane areaCarta = new JTextPane();
    private final JPanel pannelloCarta = new JPanel(new BorderLayout());
    private final JLabel etichettaContatore = new JLabel("Nessuna sessione attiva");
    private final JLabel etichettaStato = new JLabel("Scrivi un argomento e premi \"Genera Flashcard\".");

    // ---------- STATO DELLA SESSIONE DI STUDIO ----------

    /** Le carte del giro attuale. */
    private List<Flashcard> carteDelGiro = new ArrayList<>();

    /** Le carte sbagliate in questo giro: diventeranno il giro successivo. */
    private final List<Flashcard> carteDaRipassare = new ArrayList<>();

    /** Posizione della carta che stiamo mostrando (0 = prima carta). */
    private int indiceCarta = 0;

    /** Numero del giro attuale (1 = primo giro, 2 = primo recupero errori...). */
    private int numeroGiro = 0;

    // ---------- COSTRUTTORE ----------

    public FinestraApp() {
        super("Study Cards - Generatore di Flashcard con LLM");

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        getRootPane().setBorder(new EmptyBorder(12, 12, 12, 12));

        add(creaBarraSuperiore(), BorderLayout.NORTH);
        add(creaAreaCarta(), BorderLayout.CENTER);
        add(creaBarraInferiore(), BorderLayout.SOUTH);

        // La carta si gira anche con un semplice click sopra.
        MouseAdapter clickPerGirare = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evento) {
                giraCarta();
            }
        };
        pannelloCarta.addMouseListener(clickPerGirare);
        areaCarta.addMouseListener(clickPerGirare);

        // Colleghiamo i pulsanti ai metodi che devono eseguire.
        bottoneGenera.addActionListener(evento -> generaMazzo());
        bottoneGiusta.addActionListener(evento -> valutaCarta(true));
        bottoneSbagliata.addActionListener(evento -> valutaCarta(false));

        // All'avvio non c'e' ancora nessuna carta da valutare.
        bottoneGiusta.setEnabled(false);
        bottoneSbagliata.setEnabled(false);
        impostaTesto("Benvenuto!\n\nScrivi un argomento, scegli quante carte vuoi "
                + "e premi \"Genera Flashcard\".");

        setSize(760, 560);
        setLocationRelativeTo(null); // centra la finestra sullo schermo
    }

    // ---------- CREAZIONE DELL'INTERFACCIA ----------

    /** Barra in alto: argomento, numero di carte e pulsante di generazione. */
    private JPanel creaBarraSuperiore() {
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        barra.add(new JLabel("Argomento:"));
        barra.add(campoArgomento);
        barra.add(new JLabel("N. carte:"));
        barra.add(campoNumero);
        barra.add(bottoneGenera);
        return barra;
    }

    /** Area centrale: il "foglio" su cui compare domanda o risposta. */
    private JPanel creaAreaCarta() {
        areaCarta.setEditable(false); // l'utente non deve modificare il testo
        areaCarta.setFont(new Font("SansSerif", Font.PLAIN, 22));
        areaCarta.setBackground(new Color(255, 249, 224)); // giallo chiaro "carta"
        areaCarta.setBorder(new EmptyBorder(28, 28, 28, 28));
        areaCarta.setCursor(new Cursor(Cursor.HAND_CURSOR)); // manina = si puo' cliccare

        pannelloCarta.setBorder(BorderFactory.createLineBorder(new Color(190, 150, 40), 2));
        pannelloCarta.add(areaCarta, BorderLayout.CENTER);
        return pannelloCarta;
    }

    /** Barra in basso: contatore, pulsanti Giusta/Sbagliata e messaggio di stato. */
    private JPanel creaBarraInferiore() {
        JPanel rigaPulsanti = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rigaPulsanti.add(bottoneSbagliata);
        rigaPulsanti.add(bottoneGiusta);

        JPanel barra = new JPanel(new BorderLayout(8, 6));
        barra.add(etichettaContatore, BorderLayout.WEST);
        barra.add(rigaPulsanti, BorderLayout.EAST);
        barra.add(etichettaStato, BorderLayout.SOUTH);
        return barra;
    }

    // ---------- GENERAZIONE DEL MAZZO ----------

    /**
     * Chiede le flashcard all'LLM.
     * La chiamata di rete puo' durare alcuni secondi: la eseguiamo in un
     * SwingWorker, cioe' in un thread separato, per non bloccare la finestra.
     */
    private void generaMazzo() {
        String argomento = campoArgomento.getText().trim();
        if (argomento.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Scrivi prima un argomento da studiare.",
                    "Argomento mancante", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int numeroCarte = (Integer) campoNumero.getValue();

        // Durante la generazione disabilitiamo i pulsanti.
        bottoneGenera.setEnabled(false);
        bottoneGiusta.setEnabled(false);
        bottoneSbagliata.setEnabled(false);
        etichettaStato.setText("Generazione in corso...");
        impostaTesto("Sto generando " + numeroCarte + " flashcard su \"" + argomento + "\"...");

        SwingWorker<List<Flashcard>, Void> lavoratore = new SwingWorker<>() {
            @Override
            protected List<Flashcard> doInBackground() throws Exception {
                // Questo codice gira in un thread separato (non blocca la grafica).
                return servizio.generaFlashcard(argomento, numeroCarte);
            }

            @Override
            protected void done() {
                // Questo codice gira di nuovo nel thread della grafica.
                try {
                    List<Flashcard> carte = get(); // risultato oppure eccezione
                    avviaSessione(carte);
                    etichettaStato.setText("Mazzo pronto: " + carte.size() + " carte.");
                } catch (Exception errore) {
                    Throwable causa = errore.getCause() != null ? errore.getCause() : errore;
                    etichettaStato.setText("Errore durante la generazione.");
                    impostaTesto("Non sono riuscito a generare le flashcard.\n\n" + causa.getMessage());
                    JOptionPane.showMessageDialog(FinestraApp.this,
                            causa.getMessage(), "Errore", JOptionPane.ERROR_MESSAGE);
                } finally {
                    bottoneGenera.setEnabled(true);
                }
            }
        };
        lavoratore.execute();
    }

    // ---------- SESSIONE DI STUDIO ----------

    /** Prepara la sessione con le carte appena generate. */
    private void avviaSessione(List<Flashcard> carte) {
        carteDelGiro = new ArrayList<>(carte);
        carteDaRipassare.clear();
        indiceCarta = 0;
        numeroGiro = 1;

        bottoneGiusta.setEnabled(true);
        bottoneSbagliata.setEnabled(true);
        mostraCarta();
    }

    /** Mostra a schermo la carta corrente e aggiorna il contatore. */
    private void mostraCarta() {
        if (carteDelGiro.isEmpty()) {
            return;
        }

        Flashcard carta = cartaCorrente();
        impostaTesto(carta.getTestoVisibile());

        etichettaContatore.setText("Carta " + (indiceCarta + 1) + " / " + carteDelGiro.size()
                + "   -   Giro " + numeroGiro);
    }

    /** Gira la carta corrente (domanda <-> risposta). */
    private void giraCarta() {
        if (carteDelGiro.isEmpty()) {
            return; // nessuna sessione attiva
        }
        cartaCorrente().gira();
        mostraCarta();
    }

    /**
     * Registra il giudizio sulla carta corrente.
     *
     * @param esito true = Giusta, false = Sbagliata
     */
    private void valutaCarta(boolean esito) {
        if (carteDelGiro.isEmpty()) {
            return;
        }

        Flashcard carta = cartaCorrente();
        carta.valuta(esito);

        if (!esito) {
            carteDaRipassare.add(carta); // la riproporremo nel prossimo giro
        }

        indiceCarta++;

        if (indiceCarta >= carteDelGiro.size()) {
            fineGiro(); // abbiamo finito le carte di questo giro
        } else {
            mostraCarta();
        }
    }

    /**
     * Chiamato quando finisce un giro.
     * Se ci sono carte sbagliate parte un nuovo giro solo con quelle,
     * altrimenti la sessione e' completata.
     */
    private void fineGiro() {
        if (carteDaRipassare.isEmpty()) {
            impostaTesto("Hai completato tutte le carte!\n\nGiri totali: " + numeroGiro);
            etichettaContatore.setText("Sessione completata");
            bottoneGiusta.setEnabled(false);
            bottoneSbagliata.setEnabled(false);
            carteDelGiro = new ArrayList<>();
            return;
        }

        // Costruiamo il nuovo giro usando FlashcardRipasso (polimorfismo).
        List<Flashcard> nuovoGiro = new ArrayList<>();
        for (Flashcard vecchia : carteDaRipassare) {
            int erroriGiaFatti = 0;
            if (vecchia instanceof FlashcardRipasso) {
                // Se era gia' una carta di ripasso, sommiamo gli errori precedenti.
                erroriGiaFatti = ((FlashcardRipasso) vecchia).getErroriPrecedenti();
            }
            nuovoGiro.add(new FlashcardRipasso(
                    vecchia.getDomanda(),
                    vecchia.getRisposta(),
                    erroriGiaFatti + 1,
                    "Rivedi questo concetto prima della prossima verifica."));
        }

        carteDaRipassare.clear();
        carteDelGiro = nuovoGiro;
        indiceCarta = 0;
        numeroGiro++;

        etichettaStato.setText("Nuovo giro con " + nuovoGiro.size() + " carte da ripassare.");
        mostraCarta();
    }

    /** Restituisce la carta che stiamo guardando in questo momento. */
    private Flashcard cartaCorrente() {
        return carteDelGiro.get(indiceCarta);
    }

    /**
     * Scrive un testo dentro la carta, con un font leggibile e centrato.
     * JTextPane permette di applicare stili al documento (font, allineamento).
     */
    private void impostaTesto(String testo) {
        areaCarta.setText(testo);

        StyledDocument documento = areaCarta.getStyledDocument();

        // Stile dei caratteri: font e dimensione.
        SimpleAttributeSet carattere = new SimpleAttributeSet();
        StyleConstants.setFontFamily(carattere, "SansSerif");
        StyleConstants.setFontSize(carattere, 22);
        documento.setCharacterAttributes(0, documento.getLength(), carattere, false);

        // Stile del paragrafo: testo centrato.
        SimpleAttributeSet paragrafo = new SimpleAttributeSet();
        StyleConstants.setAlignment(paragrafo, StyleConstants.ALIGN_CENTER);
        documento.setParagraphAttributes(0, documento.getLength(), paragrafo, false);
    }
}
