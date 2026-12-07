/**
 * FLASHCARDRIPASSO - Sottoclasse di Flashcard usata nei giri di recupero.
 *
 * Quando una carta viene sbagliata, nel giro successivo non viene riproposta
 * come FlashcardBase ma come FlashcardRipasso: una carta che "sa" di essere
 * gia' stata sbagliata e lo ricorda all'utente.
 *
 * polimorfismo del progetto: la finestra grafica
 * tratta tutte le carte allo stesso modo (tipo Flashcard), ma il testo che
 * compare a schermo cambia a seconda della sottoclasse.
 */
public class FlashcardRipasso extends Flashcard {

    /** Quante volte questa carta e' stata sbagliata nei giri precedenti. */
    private int erroriPrecedenti;

    /** Piccolo suggerimento mostrato insieme alla risposta. */
    private String notaAiuto;

    /**
     * Costruttore: salva domanda e risposta nella superclasse e memorizza
     * il numero di errori gia' fatti e la nota di aiuto.
     */
    public FlashcardRipasso(String domanda, String risposta, int erroriPrecedenti, String notaAiuto) {
        super(domanda, risposta); // riuso del costruttore di Flashcard
        this.erroriPrecedenti = erroriPrecedenti;
        this.notaAiuto = notaAiuto;
    }

    /**
     * Sovrascrive getTestoVisibile() per aggiungere informazioni utili:
     *  - sul lato DOMANDA scrive "Carta da ripassare (N errori)"
     *  - sul lato RISPOSTA aggiunge la nota di aiuto
     *
     * La finestra grafica non sa nulla di tutto questo: chiama sempre
     * getTestoVisibile() e il testo corretto arriva da solo (polimorfismo).
     */
    @Override
    public String getTestoVisibile() {
        String testoBase = super.getTestoVisibile();

        if (!isMostrareRisposta()) {
            // Siamo sul lato domanda: ricordiamo che e' una carta da ripassare.
            return "Carta da ripassare (" + erroriPrecedenti + " errori)\n\n" + testoBase;
        }

        // Siamo sul lato risposta: aggiungiamo il suggerimento, se presente.
        if (notaAiuto != null && !notaAiuto.isBlank()) {
            return testoBase + "\n\nSuggerimento: " + notaAiuto;
        }
        return testoBase;
    }

    /** Quante volte la carta e' stata sbagliata nei giri precedenti. */
    public int getErroriPrecedenti() {
        return erroriPrecedenti;
    }
}
