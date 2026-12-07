/**
 * FLASHCARDBASE - Sottoclasse "normale" di Flashcard.
 *
 * Rappresenta una flashcard standard, quella che si usa nel primo giro di
 * studio. In piu' rispetto alla superclasse tiene il conteggio dei tentativi
 * errati fatti su questa carta.
 *
 * Ereditarieta': "extends Flashcard" = eredita domanda, risposta,
 * gira() e valuta().
 */
public class FlashcardBase extends Flashcard {

    /** Quante volte l'utente ha sbagliato questa carta. */
    private int tentativiErrati;

    /**
     * Costruttore: chiama il costruttore della superclasse (super)
     * per salvare domanda e risposta, poi azzera il contatore degli errori.
     */
    public FlashcardBase(String domanda, String risposta) {
        super(domanda, risposta); // <-- riuso del codice della superclasse
        this.tentativiErrati = 0;
    }

    /**
     * Oltre a salvare l'esito (come fa la superclasse), se l'utente ha
     * sbagliato incrementa il contatore degli errori di questa carta.
     *
     * @Override = stiamo specializzando un metodo gia' presente nella superclasse
     */
    @Override
    public void valuta(boolean esito) {
        super.valuta(esito); // esegue prima il comportamento standard
        if (!esito) {
            tentativiErrati++;
        }
    }

    /**
     * Visualizzazione standard: domanda o risposta, senza decorazioni.
     * Qui l'override e' volutamente minimo: serve a mostrare che la
     * sottoclasse puo' ridefinire il metodo della superclasse.
     */
    @Override
    public String getTestoVisibile() {
        return super.getTestoVisibile();
    }

    /** Restituisce quanti errori sono stati fatti su questa carta. */
    public int getTentativiErrati() {
        return tentativiErrati;
    }
}
