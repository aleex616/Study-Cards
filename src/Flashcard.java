/**
 * FLASHCARD - Superclasse del progetto.
 *
 * Una flashcard e' una "carta di studio": da un lato c'e' la DOMANDA,
 * dall'altro la RISPOSTA. La carta tiene anche memoria di due cose:
 *  - se al momento stiamo mostrando la risposta (mostrareRisposta)
 *  - se l'utente l'ha giudicata corretta o sbagliata (corretta)
 *
 * Questa classe e' la BASE della gerarchia: FlashcardBase e FlashcardRipasso
 * la estendono (ereditarieta') e ne specializzano il comportamento
 * (polimorfismo tramite @Override di getTestoVisibile()).
 *
 * tutti gli attributi sono "private" (incapsulamento): si leggono e si
 * modificano solo tramite i metodi pubblici qui sotto.
 */
public class Flashcard {

    // ---------- ATTRIBUTI ----------

    /** Il testo della domanda (es. "Che cos'e' una classe?"). */
    private String domanda;

    /** Il testo della risposta (es. "Un modello da cui creare oggetti"). */
    private String risposta;

    /** true = stiamo mostrando la risposta, false = stiamo mostrando la domanda. */
    private boolean mostrareRisposta;

    /** true = l'utente ha risposto bene, false = ha sbagliato. */
    private boolean corretta;

    // ---------- COSTRUTTORE ----------

    /**
     * Crea una nuova carta con domanda e risposta.
     * All'inizio la carta mostra la domanda e non e' ancora stata valutata.
     */
    public Flashcard(String domanda, String risposta) {
        this.domanda = domanda;
        this.risposta = risposta;
        this.mostrareRisposta = false; // si parte sempre dal lato domanda
        this.corretta = false;         // nessuna valutazione ancora
    }

    // ---------- METODI ----------

    /**
     * Gira la carta: se mostrava la domanda ora mostra la risposta e viceversa.
     */
    public void gira() {
        mostrareRisposta = !mostrareRisposta;
    }

    /**
     * Restituisce il testo da mostrare a schermo in questo momento:
     * la risposta se la carta e' girata, altrimenti la domanda.
     *
     * Questo metodo viene SOVRASCRITTO nelle sottoclassi: e' il punto in cui
     * si vede il polimorfismo (la finestra chiama sempre getTestoVisibile(),
     * ma ogni sottoclasse puo' rispondere in modo diverso).
     */
    public String getTestoVisibile() {
        return mostrareRisposta ? risposta : domanda;
    }

    /**
     * Registra il giudizio dell'utente sulla carta.
     *
     * @param esito true se la risposta era giusta, false se era sbagliata
     */
    public void valuta(boolean esito) {
        corretta = esito;
    }

    // ---------- GETTER (per leggere gli attributi privati) ----------

    public String getDomanda() {
        return domanda;
    }

    public String getRisposta() {
        return risposta;
    }

    public boolean isMostrareRisposta() {
        return mostrareRisposta;
    }

    public boolean isCorretta() {
        return corretta;
    }
}
