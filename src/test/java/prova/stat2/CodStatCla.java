package prova.stat2;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * Nodo dell'albero dei codici ATECO (JDK 25).
 * <p>
 * Gerarchia (in base al numero di cifre del codice normalizzato):
 *
 * <pre>
 *   sezione        A..U         (lettera, figlia della radice)
 *   divisione      01           (2 cifre, figlia della radice o di una sezione)
 *   gruppo         01.1         (3 cifre)
 *   classe         01.11        (4 cifre)
 *   categoria      01.11.1      (5 cifre)
 *   sottocategoria 01.11.10     (6 cifre)
 * </pre>
 *
 * Si crea la radice con {@code new CodStat()} e poi si usano {@link #addNodo},
 * {@link #get} e {@link #moveNodo}.<br/>
 * Il <code>codice</code> e' l'identificatore univoco del nodo: viene
 * normalizzato (spazi e punti rimossi, maiuscolo), quindi "01.11.10" e "011110"
 * sono lo stesso codice.<br/>
 * <b>Invariante</b>: il codice di un nodo a 3-6 cifre e' sempre il codice del
 * padre piu' una cifra. Fanno eccezione solo sezioni e divisioni, il cui padre
 * (radice o sezione) non e' deducibile dal codice. {@link #moveNodo} ricodifica
 * il nodo spostato e tutto il suo sottoalbero per mantenere l'invariante.<br/>
 * Le operazioni lavorano sull'intero albero cui il nodo appartiene, tranne
 * {@link #get} che cerca solo nel sottoalbero. Non e' thread-safe.
 */
public final class CodStatCla {

  private static final int MAX_CIFRE = 6;
  // private static final Pattern SEZIONE = Pattern.compile("[A-U]");
  private static final Pattern CIFRE = Pattern.compile("[\\d.]{2,6}");

  private String                        codice;                       // es: 01.02.03, con punti
  private String                        descrizione = "";
  private CodStatCla                    padre;                        // null solo per la radice
  private final Map<String, CodStatCla> figli       = new TreeMap<>();
  private final CodStatCla              radice;                       // radice dell'albero
  private final Map<String, CodStatCla> indice;                       // codice -> nodo (condiviso, tenuto dalla radice)

  /** Crea una nuova radice (albero vuoto). */
  public CodStatCla() {
    this.codice = "";
    this.radice = this;
    this.indice = new HashMap<>();
  }

  private CodStatCla(String codice, CodStatCla radice) {
    this.codice = codice;
    this.radice = radice;
    this.indice = radice.indice;
  }

  // ------------------------------------------------------------------ API

  /**
   * Cerca il nodo con il codice indicato nel sottoalbero di questo nodo
   * (incluso se stesso).
   *
   * @return il nodo, oppure {@code null} se non esiste o il codice non e'
   *         valido
   */
  public CodStatCla get(String szAteco) {
    final String c;
    try {
      c = CodStatCla.normalizza(szAteco);
    } catch (IllegalArgumentException e) {
      return null;
    }
    CodStatCla n = indice.get(c);
    return n != null && (n == this || n.discendeDi(this)) ? n : null;
  }

  /**
   * Aggiunge il nodo con il codice indicato, creando se necessario gli antenati
   * mancanti (es. aggiungendo "01.11.10" si creano anche "01", "01.1", "01.11",
   * "01.11.1"). Se il nodo esiste gia' viene restituito senza modifiche. Le
   * divisioni (2 cifre) e le sezioni (lettera) vengono agganciate alla radice.
   *
   * @return il nodo aggiunto (o quello gia' presente)
   * @throws IllegalArgumentException
   *           se il codice non e' valido
   */
  public CodStatCla addNodo(String szAteco) {
    return radice.aggiungi(CodStatCla.normalizza(szAteco));
  }

  /**
   * Sposta {@code nodFrom} (con tutto il suo sottoalbero) sotto
   * {@code fatherTo} e ricalcola i codici in modo che restino coerenti con la
   * nuova posizione:
   * <ul>
   * <li>sotto un nodo a cifre, il nodo prende il codice del nuovo padre + una
   * cifra (si tenta di mantenere l'ultima cifra attuale, altrimenti la prima
   * libera 0-9); i discendenti vengono ricodificati di conseguenza, quindi il
   * livello logico dell'intero sottoalbero cambia;</li>
   * <li>sotto la radice o una sezione sono ammesse solo le divisioni (e le
   * sezioni sotto la radice), il cui codice non cambia.</li>
   * </ul>
   * I vecchi codici del sottoalbero spostato non sono piu' validi per
   * {@link #get}.
   *
   * @return il nodo spostato (con il nuovo codice)
   * @throws IllegalArgumentException
   *           se i parametri sono null, di alberi diversi, se si sposta la
   *           radice, se si crea un ciclo, o se la nuova posizione non e'
   *           rappresentabile (sottocategoria come padre, piu' di 6 cifre,
   *           nessuna cifra libera, nodo non divisione sotto radice/sezione)
   */
  public CodStatCla moveNodo(CodStatCla nodFrom, CodStatCla fatherTo) {
    if (nodFrom == null || fatherTo == null)
      throw new IllegalArgumentException("nodFrom e fatherTo non possono essere null");
    if (nodFrom.radice != radice || fatherTo.radice != radice)
      throw new IllegalArgumentException("I nodi devono appartenere allo stesso albero");
    if (nodFrom == radice)
      throw new IllegalArgumentException("La radice non puo' essere spostata");
    if (fatherTo == nodFrom || fatherTo.discendeDi(nodFrom))
      throw new IllegalArgumentException("Spostamento non valido: " + fatherTo + " e' " + nodFrom + " o un suo discendente");
    if (nodFrom.padre == fatherTo)
      return nodFrom;

    // tutti i controlli avvengono prima di modificare l'albero
    final String nuovo = nuovoCodice(nodFrom, fatherTo);

    nodFrom.padre.figli.remove(nodFrom.codice);
    if ( !nuovo.equals(nodFrom.codice))
      nodFrom.ricodifica(nuovo);
    fatherTo.figli.put(nodFrom.codice, nodFrom);
    nodFrom.padre = fatherTo;
    return nodFrom;
  }

  // ------------------------------------------------------------ accessori

  /** Codice normalizzato senza punti (es. "011110"); "" per la radice. */
  public String getCodice() {
    return codice;
  }

  /** Codice nel formato ufficiale con punti (es. "01.11.10"). */
  //  public String getCodiceFormattato() {
  //    if (isRadice() || codice.length() <= 2)
  //      return codice;
  //    var sb = new StringBuilder(codice.substring(0, 2)).append('.');
  //    sb.append(codice, 2, Math.min(4, codice.length()));
  //    if (codice.length() > 4)
  //      sb.append('.').append(codice, 4, codice.length());
  //    return sb.toString();
  //  }
  //  
  public String getCodiceFormattato() {
    if (isRadice() || codice.length() <= 2)
      return codice;
    StringBuilder sb = new StringBuilder();
    sb.append(buildCodicePadre(sb));
    sb.append(".").append(codice, 0, 2);
    return sb.toString();
  }

  private String buildCodicePadre(StringBuilder sb) {
    if (padre == null)
      return sb.toString();
    padre.buildCodicePadre(sb);
    int n = codice.lastIndexOf('.');
    if (n > 0)
      sb.append(codice, n, codice.length()).append('.');
    return sb.toString();
  }

  public String getDescrizione() {
    return descrizione;
  }

  public CodStatCla setDescrizione(String descrizione) {
    this.descrizione = descrizione == null ? "" : descrizione;
    return this;
  }

  public CodStatCla getPadre() {
    return padre;
  }

  public boolean isRadice() {
    return this == radice;
  }

  /** Figli in ordine di codice (vista non modificabile). */
  public Collection<CodStatCla> getFigli() {
    return Collections.unmodifiableCollection(figli.values());
  }

  /**
   * Livello logico in base al codice (coincide con la posizione grazie alla
   * ricodifica).
   */
  public String getLivello() {
    if (isRadice())
      return "radice";
    // if (isSezione()) return "sezione";
    return switch (codice.length()) {
      case 2 -> "divisione";
      case 3 -> "gruppo";
      case 4 -> "classe";
      case 5 -> "categoria";
      default -> "sottocategoria";
    };
  }

  /** Profondita' nell'albero (radice = 0). */
  public int getProfondita() {
    int d = 0;
    for (CodStatCla n = padre; n != null; n = n.padre)
      d++;
    return d;
  }

  @Override
  public String toString() {
    return isRadice() ? "<radice>" : getCodiceFormattato();
  }

  /** Stampa indentata del sottoalbero. */
  public String toTreeString() {
    var sb = new StringBuilder();
    stampa(sb, 0);
    return sb.toString();
  }

  // ------------------------------------------------------------- interni

  private CodStatCla aggiungi(String c) {
    CodStatCla esistente = indice.get(c);
    if (esistente != null)
      return esistente;

    String codPadre = CodStatCla.codicePadre(c);
    CodStatCla p = codPadre == null ? this : aggiungi(codPadre);

    var nodo = new CodStatCla(c, this);
    nodo.padre = p;
    p.figli.put(c, nodo);
    indice.put(c, nodo);
    return nodo;
  }

  /**
   * Codice del padre "naturale": null per sezioni e divisioni (padre = radice).
   */
  private static String codicePadre(String c) {
    // return c.length() == 2 ? null : c.substring(0, c.length() - 1);
    int n = c.lastIndexOf(".");
    String cod = n >= 0 ? c.substring(0, n) : null;
    return cod;
  }

  /**
   * Calcola il codice che {@code nodo} avra' sotto {@code nuovoPadre}, senza
   * modificare nulla.
   */
  private String nuovoCodice(CodStatCla nodo, CodStatCla nuovoPadre) {
    // final boolean sezione = nodo.isSezione();
    final boolean divisione = /* !sezione && */ nodo.codice.length() == 2;

    if (nuovoPadre.isRadice()) {
      if (/* !sezione && */ !divisione)
        throw new IllegalArgumentException(nodo + " non e' una sezione ne' una divisione: sotto la radice non e' ammesso");
      return nodo.codice;
    }
    //    if (nuovoPadre.isSezione()) {
    //    if ( !divisione)
    //      throw new IllegalArgumentException(nodo + " non e' una divisione: sotto la sezione " + nuovoPadre + " non e' ammesso");
    //    return nodo.codice;
    //          }

    // il nuovo padre ha un codice numerico
    //    if (sezione)
    //      throw new IllegalArgumentException("Una sezione puo' stare solo sotto la radice");
    final String base = nuovoPadre.codice;
    if (base.length() + 1 + nodo.altezza() > MAX_CIFRE)
      throw new IllegalArgumentException(
          "Spostamento impossibile: il sottoalbero di " + nodo + " supererebbe " + MAX_CIFRE + " cifre sotto " + nuovoPadre);

    final char preferita = nodo.codice.charAt(nodo.codice.length() - 1);
    String candidato = base + preferita;
    if ( !indice.containsKey(candidato))
      return candidato;
    for (char d = '0'; d <= '9'; d++) {
      candidato = base + d;
      if ( !indice.containsKey(candidato))
        return candidato;
    }
    throw new IllegalArgumentException("Nessuna cifra libera sotto " + nuovoPadre);
  }

  /**
   * Cambia il codice di questo nodo e, di conseguenza, di tutti i discendenti
   * (aggiorna anche l'indice).
   */
  private void ricodifica(String nuovoCodice) {
    final String vecchio = codice;
    indice.remove(vecchio);
    codice = nuovoCodice;
    indice.put(codice, this);

    var vecchiFigli = new ArrayList<>(figli.values());
    figli.clear(); // le chiavi cambiano: si ricostruisce la mappa
    for (CodStatCla f : vecchiFigli) {
      f.ricodifica(nuovoCodice + f.codice.substring(vecchio.length()));
      figli.put(f.codice, f);
    }
  }

  //    private boolean isSezione() {
  //        return SEZIONE.matcher(codice).matches();
  //    }

  /** Numero di livelli sotto questo nodo (0 se foglia). */
  private int altezza() {
    int h = 0;
    for (CodStatCla f : figli.values())
      h = Math.max(h, 1 + f.altezza());
    return h;
  }

  /** true se questo nodo e' un discendente (proprio) di {@code avo}. */
  private boolean discendeDi(CodStatCla avo) {
    for (CodStatCla n = padre; n != null; n = n.padre)
      if (n == avo)
        return true;
    return false;
  }

  private static String normalizza(String szAteco) {
    if (szAteco == null)
      throw new IllegalArgumentException("Codice ATECO nullo");
    // String c = szAteco.replaceAll("[\\s.]", "").toUpperCase();
    String c = szAteco.replaceAll("[\\s]", "").toUpperCase();
    if ( /* !SEZIONE.matcher(c).matches() && */ !CIFRE.matcher(c).matches())
      throw new IllegalArgumentException("Codice ATECO non valido: '" + szAteco + "'");
    return c;
  }

  private void stampa(StringBuilder sb, int livello) {
    sb.append("  ".repeat(livello)).append(this);
    if ( !descrizione.isEmpty())
      sb.append(" - ").append(descrizione);
    sb.append('\n');
    for (CodStatCla f : figli.values())
      f.stampa(sb, livello + 1);
  }
}
