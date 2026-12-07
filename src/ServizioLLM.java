import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * SERVIZIOLLM - parla con Google AI Studio
 *
 * Il suo unico compito e' trasformare un ARGOMENTO scritto dall'utente in una
 * lista di oggetti Flashcard, usando una chiamata HTTP alle API di Google.
 *
 *
 * Configurazione: file "config.properties" nella cartella del progetto.
 *   api.key   = la chiave presa da aistudio.google.com
 *   api.model = modello Gemini da usare (es. gemini-3.5-flash)
 */
public class ServizioLLM {

    /** Valore finto del file di configurazione: se c'e' ancora, la chiave non e' stata impostata. */
    private static final String SEGNAPOSTO_CHIAVE = "INSERISCI_QUI_LA_TUA_API_KEY";

    /** Indirizzo base delle API Gemini (poi si aggiungono modello e chiave). */
    private static final String INDIRIZZO_BASE = "https://generativelanguage.googleapis.com/v1beta/models/";

    private final String apiKey;   // chiave segreta di Google AI Studio
    private final String modello;  // nome del modello Gemini

    /**
     * Costruttore: legge la configurazione dal file config.properties.
     * Se il file manca, apiKey resta vuota e la generazione mostrera' un errore.
     */
    public ServizioLLM() {
        Properties proprieta = new Properties();
        Path fileConfig = Path.of("config.properties");

        if (Files.exists(fileConfig)) {
            try (InputStream in = Files.newInputStream(fileConfig)) {
                proprieta.load(in); // carica le righe "chiave=valore"
            } catch (IOException e) {
                System.out.println("Attenzione: config.properties non leggibile: " + e.getMessage());
            }
        }

        this.apiKey = proprieta.getProperty("api.key", "").trim();

        // Se il modello non e' scritto nel file, usiamo un default.
        String modelloLetto = proprieta.getProperty("api.model", "").trim();
        this.modello = modelloLetto.isEmpty() ? "gemini-2.5-flash" : modelloLetto;
    }

    /**
     * Chiede a Gemini di generare le flashcard e le restituisce come oggetti Java.
     *
     * @param argomento   tema scelto dall'utente (es. "la cellula")
     * @param numeroCarte quante carte generare (es. 20)
     * @return lista di Flashcard pronte per la sessione di studio
     * @throws IOException se manca la chiave, manca internet o l'API risponde male
     */
    public List<Flashcard> generaFlashcard(String argomento, int numeroCarte)
            throws IOException, InterruptedException {

        // 1) Senza API key non si puo' fare nulla: messaggio chiaro all'utente.
        if (apiKey.isEmpty() || apiKey.equals(SEGNAPOSTO_CHIAVE)) {
            throw new IOException("Manca la API key di Google AI Studio.\n"
                    + "Prendila da aistudio.google.com e scrivila in config.properties (api.key=...).");
        }

        // 2) Indirizzo completo: modello + azione + chiave.
        String indirizzo = INDIRIZZO_BASE + modello + ":generateContent?key=" + apiKey;

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .build();

        HttpRequest richiesta = HttpRequest.newBuilder()
                .uri(URI.create(indirizzo))
                .timeout(Duration.ofSeconds(90))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        costruisciRichiesta(argomento, numeroCarte), StandardCharsets.UTF_8))
                .build();

        // 3) Invio della richiesta. Se non c'e' internet arriva un'eccezione di rete.
        HttpResponse<String> risposta;
        try {
            risposta = client.send(richiesta, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException erroreRete) {
            throw new IOException("Impossibile contattare Google AI Studio.\n"
                    + "Controlla la connessione internet.\n" + erroreRete.getMessage(), erroreRete);
        }

        // 4) Se Google risponde con un errore (chiave sbagliata, quota finita...), lo mostriamo.
        if (risposta.statusCode() != 200) {
            throw new IOException("Errore API (codice " + risposta.statusCode() + ").\n"
                    + accorcia(risposta.body()));
        }

        // 5) Estraiamo il testo prodotto dal modello e lo trasformiamo in Flashcard.
        return interpretaFlashcard(estraiTesto(risposta.body()));
    }

    /**
     * Costruisce il JSON da inviare a Gemini.
     * Chiediamo un formato rigido ("domanda | risposta" una per riga) perche'
     * e' molto piu' semplice da leggere rispetto a un JSON annidato.
     */
    private String costruisciRichiesta(String argomento, int numeroCarte) {
        String prompt = "Crea esattamente " + numeroCarte
                + " flashcard sull'argomento: \"" + argomento + "\".\n"
                + "Una flashcard per riga, nel formato esatto: domanda | risposta\n"
                + "Domande brevi e chiare, risposte di massimo 2 righe, in italiano.\n"
                + "Rispondi SOLO con le righe richieste: nessuna introduzione, "
                + "nessuna numerazione, nessun markdown.";

        return """
                {
                  "contents": [
                    { "parts": [ { "text": "%s" } ] }
                  ]
                }
                """.formatted(escapizza(prompt));
    }

    /** Rende una stringa sicura da inserire dentro un valore JSON. */
    private static String escapizza(String testo) {
        return testo
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    /**
     * Estrae il campo "text" dalla risposta JSON di Gemini.
     *
     * La risposta ha questa forma (semplificata):
     *   { "candidates": [ { "content": { "parts": [ { "text": "..." } ] } } ] }
     *
     * Non usiamo librerie esterne: cerchiamo "text", poi leggiamo la stringa
     * gestendo i caratteri di escape (a capo, virgolette, lettere accentate).
     */
    private static String estraiTesto(String json) throws IOException {
        int posizione = json.indexOf("\"text\"");
        if (posizione < 0) {
            throw new IOException("La risposta di Gemini non contiene testo.\n" + accorcia(json));
        }

        // Ci spostiamo dopo i due punti e saltiamo eventuali spazi.
        posizione = json.indexOf(':', posizione) + 1;
        while (posizione < json.length() && Character.isWhitespace(json.charAt(posizione))) {
            posizione++;
        }
        if (posizione >= json.length() || json.charAt(posizione) != '"') {
            throw new IOException("Formato della risposta non riconosciuto.\n" + accorcia(json));
        }

        // Leggiamo la stringa carattere per carattere.
        StringBuilder testo = new StringBuilder();
        posizione++; // saltiamo la virgoletta di apertura
        while (posizione < json.length()) {
            char carattere = json.charAt(posizione);

            if (carattere == '\\') {
                char escape = json.charAt(posizione + 1);
                switch (escape) {
                    case 'n' -> testo.append('\n');
                    case 't' -> testo.append('\t');
                    case 'r' -> testo.append('\r');
                    case '"' -> testo.append('"');
                    case '\\' -> testo.append('\\');
                    case '/' -> testo.append('/');
                    case 'u' -> {
                        // Codice Unicode tipo \u00e8: quattro cifre esadecimali.
                        testo.append((char) Integer.parseInt(
                                json.substring(posizione + 2, posizione + 6), 16));
                        posizione += 4;
                    }
                    default -> testo.append(escape);
                }
                posizione += 2;
            } else if (carattere == '"') {
                break; // fine della stringa
            } else {
                testo.append(carattere);
                posizione++;
            }
        }
        return testo.toString();
    }

    /**
     * Trasforma il testo prodotto dal modello in una lista di Flashcard.
     * Ogni riga deve avere la forma: "domanda | risposta".
     * Le righe senza "|" vengono ignorate (a volte il modello aggiunge titoli).
     */
    private List<Flashcard> interpretaFlashcard(String testo) throws IOException {
        List<Flashcard> carte = new ArrayList<>();

        for (String riga : testo.split("\\R")) {   // "\\R" = qualsiasi tipo di a capo
            String linea = riga.trim();
            if (linea.isEmpty()) {
                continue;
            }

            int separatore = linea.indexOf('|');   // primo "|" della riga
            if (separatore < 0) {
                continue;                          // riga senza separatore: la saltiamo
            }

            String domanda = pulisciTesto(linea.substring(0, separatore));
            String risposta = pulisciTesto(linea.substring(separatore + 1));

            if (!domanda.isEmpty() && !risposta.isEmpty()) {
                // Ogni carta nasce come FlashcardBase (primo giro di studio).
                carte.add(new FlashcardBase(domanda, risposta));
            }
        }

        if (carte.isEmpty()) {
            throw new IOException("Gemini non ha restituito flashcard nel formato atteso.\n"
                    + accorcia(testo));
        }
        return carte;
    }

    /** Toglie spazi, numerazioni iniziali ("1.", "2)") ed elenchi ("- ", "* "). */
    private static String pulisciTesto(String testo) {
        String pulito = testo.trim();
        pulito = pulito.replaceFirst("^\\d+[.)]\\s*", ""); // es. "1. " oppure "2) "
        pulito = pulito.replaceFirst("^[-*]\\s*", "");    // es. "- " oppure "* "
        return pulito.trim();
    }

    /** Accorcia i testi lunghi, cosi' il messaggio di errore resta leggibile. */
    private static String accorcia(String testo) {
        return testo.length() <= 400 ? testo : testo.substring(0, 400) + "...";
    }
}
