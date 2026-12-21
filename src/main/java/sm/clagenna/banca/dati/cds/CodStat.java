package sm.clagenna.banca.dati.cds;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.opencsv.exceptions.CsvException;

import lombok.Data;
import lombok.Setter;
import sm.clagenna.stdcla.sql.Dataset;
import sm.clagenna.stdcla.sql.DtsRow;
import sm.clagenna.stdcla.sql.SqlTypes;
import sm.clagenna.stdcla.utils.Utils;
import sm.clagenna.stdcla.utils.sys.ex.DatasetException;

@Data
public class CodStat implements Comparable<CodStat>, Cloneable {
  private static final Logger s_log           = LogManager.getLogger(CodStat.class);
  public static final String  CSZ_COD_RADICE  = "00";
  public static final String  CSZ_DESC_RADICE = "<Radice>";
  private static final String COL_CODICE      = "codice";
  private static final String COL_DESCR       = "descr";
  private static final String COL_DARE        = "dare";
  private static final String COL_AVERE       = "avere";
  @Setter
  private static int          maxStringRows   = 60;

  private int                idCodStat;
  private int                nodNum;
  private String             codice;
  private int                livello;
  private int                qtaMovs;
  private String             descr;
  private BigDecimal         dare;
  private BigDecimal         avere;
  private CodStat            radice;
  private CodStat            padre;
  private Set<CodStat>       figli;
  private boolean            expanded;
  private boolean            matched;
  private int                qtaStringRows;
  private ArrayList<CodStat> liDeleted;
  private boolean            deletedFromDB;
  private boolean            modified;

  public CodStat() {
    clear();
  }

  public CodStat(String codice, String descr) {
    clear();
    setCodice(codice);
    setDescr(descr);
  }

  public CodStat(int idCodStat, String codice, String descr) {
    clear();
    setIdCodStat(idCodStat);
    setCodice(codice);
    setDescr(descr);
  }

  public void clear() {
    idCodStat = 0;
    nodNum = 0;
    livello = 0;
    codice = CSZ_COD_RADICE;
    descr = CSZ_DESC_RADICE;
    radice = this;
    padre = null;
    figli = new TreeSet<>();
    dare = BigDecimal.ZERO;
    avere = BigDecimal.ZERO;
    matched = false;
    expanded = false;
  }

  public CodStat assign(CodStat cds) {
    if (null == cds)
      return this;
    idCodStat = cds.getIdCodStat();
    nodNum = cds.getNodNum();
    codice = cds.getCodice();
    livello = cds.getLivello();
    descr = cds.getDescr();
    dare = cds.getDare();
    avere = cds.getAvere();
    radice = cds.getRadice();
    padre = cds.getPadre();
    figli = cds.getFigli();
    matched = cds.isMatched();
    expanded = cds.isExpanded();
    return this;
  }

  /**
   * Imposta il codice statistico (normalizzandolo) del nodo corrente,
   * aggiornando anche il {@link #livello} e il {@link #nodNum} del nodo
   * corrente
   *
   * @param cod
   *          il codice statistico da impostare, es: "01.02.03"
   */
  public void setCodice(String cod) {
    this.codice = CodStat.normalizza(cod);
    List<Integer> li = Utils.stringToIntArray(cod, ".");
    if (null != li && li.size() > 0) {
      nodNum = li.get(li.size() - 1);
      livello = li.size();
    } else {
      nodNum = 0;
      livello = 0;
    }
  }

  /**
   * Imposta {@link #matched} in base alla stringa parziale fornita in
   * <code>p_sz</code>. Se la stringa e' contenuta nella nostra descrizione
   * allora {@link #matched} = true altrimenti false.<br/>
   * Serve per evindenziare dinamicamente i nodi del treeView quando si cerca un
   * codice statistico in base ad una parola della sua descrizione
   *
   * @param p_sz
   *          la stringa da cercare
   * @return true se la stringa &quot;match-a&quot; la descrizione
   */
  public boolean matchDescr(String p_sz) {
    setMatched(false);
    if (null == p_sz || p_sz.length() < 2 || null == descr || descr.length() < 2)
      return isMatched();
    setMatched(descr.toLowerCase().contains(p_sz.toLowerCase()));
    return isMatched();
  }

  public boolean hasFigli() {
    return null != figli && figli.size() > 0;
  }
  
  /**
   * Aggiunge un nodo alla struttura ad albero con il nodo fornito (orfano di
   * solito perchè letto sequenzialmente dal DB). <br/>
   * Questo viene eseguito sempre sul nodo radice
   *
   * @param cds
   *          il nodo da aggiungere
   * @return il nodo foglia aggiunto, o null se non è stato possibile
   *         aggiungerlo
   */
  public CodStat addNodo(CodStat cds) {
    if (null == cds)
      return null;
    CodStat nod = addNodo(cds.getDescr(), cds.getCodice());
    nod.setIdCodStat(cds.getIdCodStat()); // id del record DB
    nod.setQtaMovs(cds.getQtaMovs()); // qta movimenti associati a quel codice statistico
    nod.addDare(cds.getDare());
    nod.addAvere(cds.getAvere());
    return nod;
  }

  /**
   * @see #addNodo(String, List)
   * @param pszDescr
   *          descrizione del nodo foglia da aggiungere
   * @param Il
   *          codice in formato ATECO del nodo da aggiungere, es: "01.02.03"
   * @return il nodo foglia aggiunto, o null se non è stato possibile
   *         aggiungerlo
   */
  public CodStat addNodo(String pszDescr, String pszCod) {
    List<Integer> arrcd = Utils.stringToIntArray(pszCod, ".");
    return addNodo(pszDescr, arrcd);
  }

  /**
   * @see #addNodo(String, List)
   * @param pszDescr
   *          descrizione del nodo foglia da aggiungere
   * @param arrcd
   *          lista di interi che rappresentano il codice del nodo da
   *          aggiungere, es: [1, 2, 3] -> "01.02.03"
   * @return il nodo foglia aggiunto, o null se non è stato possibile
   *         aggiungerlo
   */
  public CodStat addNodo(String pszDescr, Integer... arrcd) {
    return addNodo(pszDescr, List.of(arrcd));
  }

  /**
   * Aggiunge un nodo dalla {@link #radice} alla struttura ad albero, creando i
   * nodi intermedi se non esistono.
   *
   * @param pszDescr
   *          descrizione del nodo foglia da aggiungere
   * @param arrcd
   *          lista di interi che rappresentano il codice del nodo da
   *          aggiungere, es: [1, 2, 3] -> "01.02.03"
   * @return il nodo foglia aggiunto, o null se non è stato possibile
   *         aggiungerlo
   */
  public CodStat addNodo(String pszDescr, List<Integer> arrcd) {
    if (null == arrcd || arrcd.size() == 0) {
      s_log.error("addNodo: codice nullo o vuoto, descr: {}", pszDescr);
      return null;
    }
    // 1) partendo dalla radice, in scendo verso il nodo da aggiungere, creando i nodi intermedi se non esistono
    int i = 0;
    CodStat pdr = radice;
    for (int inod : arrcd) {
      if (inod < 0) {
        s_log.error("addNodo: codice negativo, descr: {}, arrcd: {}", pszDescr, Utils.arrayToString(arrcd, "."));
        return null;
      }
      // 2) cerco il nodo genitore, se non esiste lo creo
      String szCodice = Utils.arrayToString(arrcd.subList(0, ++i), ".");
      // 2) cerco il nodo corrente tra i figli del padre
      CodStat found = null;
      if (null != pdr && null != pdr.getFigli()) {
        found = pdr.getFigli() //
            .stream() //
            .filter(n -> n.getCodice().equals(szCodice)) //
            .findFirst()//
            .orElse(null);
      }
      if (null == found) {
        // 3) se non esiste, lo creo e lo aggiungo ai figli del padre
        found = new CodStat();
        found.setNodNum(inod);
        found.setLivello(i);
        found.setCodice(szCodice);
        found.setDescr("++Nodo++ : " + szCodice);
        found.setPadre(pdr);
        found.setRadice(radice);
        pdr.addFiglio(found);
      }
      // found.setExpanded(found.getLivello() == 1);
      pdr = found;
    }
    pdr.setDescr(pszDescr);
    return pdr;
  }

  public void setExpanded(boolean bv) {
    // System.out.printf("CodStat.setExpanded(%s)\n", getCodice() + " -> " + bv);
    CodStat curr = this;
    while (null != curr) {
      curr.expanded = bv;
      curr = curr.getPadre();
    }
  }

  private void addFiglio(CodStat newFiglio) {
    // 1) verifico che sia presente il Set dei figli, se non lo è lo creo
    if (null == figli)
      figli = new TreeSet<>();
    // 2) verifico che non esista già un figlio con lo stesso noNum
    CodStat found = figli.stream() //
        .filter(n -> n.getNodNum() == newFiglio.getNodNum()) //
        .findFirst() //
        .orElse(null);
    if (null != found) {
      // 3) se esiste, genero un nuovo codice per il figlio da aggiungere
      // s_log.warn("figlio di {} con stesso codice già presente: {}", found.getCodice(), newFiglio.getNodNum());
      int figNo = newFiglio.getNodNum();
      boolean libero = false;
      while ( !libero) {
        libero = true;
        for (CodStat f : figli) {
          if (f.getNodNum() == figNo) {
            figNo++;
            libero = false;
            break;
          }
        }
      }
      newFiglio.setNodNum(figNo);
      newFiglio.ricalibraCodice();
      s_log.warn("figlio di {} con stesso codice già presente: figlio {} nodoNum {}", //
          found.getCodice(), newFiglio.getCodice(), figNo);
    }
    figli.add(newFiglio);
  }

  /**
   * Cerca un nodo nella struttura ad albero a partire dalla {@link #radice}
   *
   * @param pszCod
   *          codice del nodo da cercare, es: "01.02.03"
   * @return il nodo trovato, o null se non esiste
   */
  public CodStat find(String pszCod) {
    if (null == pszCod || pszCod.isEmpty())
      return null;
    // riporto i codici a 2 cifre per ogni livello, es: 1.2.3 -> 01.02.03
    String szCod = CodStat.normalizza(pszCod.trim());
    if (szCod.equals(codice))
      return this;
    if (hasFigli()) {
      for (CodStat figlio : figli) {
        CodStat found = figlio.find(pszCod);
        if (null != found)
          return found;
      }
    }
    return null;
  }

  /**
   * Cerca un nodo nella struttura ad albero a partire dalla {@link #radice}
   * alla ricerca di quel "idCodStat"
   *
   * @param pszCod
   *          codice del nodo da cercare, es: "01.02.03"
   * @return il nodo trovato, o null se non esiste
   */
  public CodStat find(int idCod) {
    if (idCod <= 0)
      return null;
    if (idCod == idCodStat)
      return this;
    if (hasFigli()) {
      for (CodStat figlio : figli) {
        CodStat found = figlio.find(idCod);
        if (null != found)
          return found;
      }
    }
    return null;
  }

  /**
   * Cerca il primo codice libero tra i figli di questo nodo, e lo restituisce
   * come nuovo nodo foglia con descrizione "++Nuovo Nodo++ : &lt;codice&gt;"
   *
   * @return il nuovo nodo foglia con codice libero, o null se non è stato
   *         possibile trovarne uno
   */
  public CodStat findFirstFreeCode() {
    List<Integer> li = Utils.stringToIntArray(getCodice(), ".");
    int figNo = 1;
    boolean libero = false;
    while (hasFigli() && !libero) {
      libero = true;
      for (CodStat f : figli) {
        if (f.getNodNum() == figNo) {
          figNo++;
          libero = false;
          break;
        }
      }
    }
    ArrayList<Integer> li2 = new ArrayList<Integer>(li);
    li2.add(figNo);
    String szFreeCod = Utils.arrayToString(li2, ".");
    CodStat newFiglio = new CodStat(szFreeCod, "++Nuovo Nodo++ : " + szFreeCod);
    newFiglio.setNodNum(figNo);
    newFiglio.setLivello(getLivello() + 1);
    newFiglio.setPadre(this);
    newFiglio.setRadice(radice);
    return newFiglio;
  }

  public CodStat findMatched(String p_sz) {
    clearMatched();
    if (null == p_sz || p_sz.isEmpty())
      return null;
    if (isMatched())
      return this;
    if (hasFigli()) {
      for (CodStat figlio : figli) {
        CodStat found = figlio.findMatched(p_sz);
        if (null != found)
          return found;
      }
    }
    return null;
  }

  public boolean isInDB() {
    return idCodStat > 0;
  }

  public CodStat costruisciPadre(CodStat radice) {
    if (null == radice) {
      s_log.error("costruisciPadre: radice nulla per il nodo {}", getCodice());
      return this;
    }
    setRadice(radice);
    // 1) elenco i numeri dei nodi del codice corrente, es: 05.31 -> [5, 31]
    List<Integer> li = Utils.stringToIntArray(getCodice(), ".");
    // 2) se la lista ha meno di 2 elementi, allora il nodo padre e' la radice
    if (li.size() < 2) {
      setPadre(radice);
      setLivello(1);
      radice.addFiglio(this);
      setModified(true);
      return radice;
    }
    // 3) risalgo l'albero a partire dalla radice, creando i nodi intermedi se non esistono, fino ad arrivare al nodo padre del nodo corrente
    CodStat pdr = radice;
    for (int i = 0; i < li.size() - 1; i++) {
      int inod = li.get(i);
      String szCodice = Utils.arrayToString(li.subList(0, i + 1), ".");
      CodStat found = pdr.find(szCodice);
      if (null == found) {
        found = new CodStat();
        found.setNodNum(inod);
        found.setModified(true);
        found.setLivello(i + 1);
        found.setCodice(szCodice);
        found.setDescr("++Nodo++ : " + szCodice);
        found.setPadre(pdr);
        found.setRadice(radice);
        pdr.addFiglio(found);
      }
      pdr = found;
    }
    setPadre(pdr);
    setRadice(radice);
    setLivello(pdr.getLivello() + 1);
    pdr.addFiglio(this);
    return this;
  }

  /**
   * Cancella il nodo fornito (Nodo garantito! per questo <code>private</code>)
   * dalla radice della struttura ad albero,
   * <ol>
   * <li>aggiornando i totali di dare/avere del padre</li>
   * <li>iscrivendo il nodo piu figli nella lista {@link #liDeleted} dei
   * cancellati della {@link #radice}</li>
   * <li>rimuovendo il nodo stesso dal padre</li>
   * </ol>
   *
   * @return il nodo cancellato, o null se non è stato possibile cancellarlo
   */
  private CodStat deleteNodo(CodStat delNo) {
    CodStat padre = delNo.getPadre();
    padre.subtractAvere(getAvere());
    padre.subtractDare(getDare());
    iscriviACancellazione(delNo);
    padre.getFigli().remove(delNo);
    return delNo;
  }

  /**
   * Cerca il nodo nella struttura ad albero, se lo trova, lo cancella dalla
   * radice della struttura ad albero:
   * <ol>
   * <li>aggiornando i totali di dare/avere del padre</li>
   * <li>iscrivendo il nodo piu figli nella lista {@link #liDeleted} dei
   * cancellati della {@link #radice}</li>
   * <li>rimuovendo il nodo stesso dal padre</li>
   * </ol>
   *
   * @return il nodo cancellato, o null se non è stato possibile cancellarlo
   */
  public CodStat delete(String szCds) {
    CodStat delNo = radice.find(szCds);
    if (null == delNo) {
      s_log.error("delete: non trovo il nodo da cancellare {}", szCds);
      return null;
    }
    return deleteNodo(delNo);
  }

  public CodStat delete(CodStat pDelNo) {
    if (null == pDelNo) {
      s_log.error("delete: nodo da cancellare nullo");
      return null;
    }
    // Lo cerco nella struttura ad albero a partire dalla radice
    // potrebbe essere un copia di un nodo, quindi non posso fare il confronto con equals()
    CodStat delNo = radice.find(pDelNo.getCodice());
    if (null == delNo) {
      s_log.error("delete: non trovo il nodo da cancellare {}", pDelNo.getCodice());
      return null;
    }
    return deleteNodo(delNo);
  }

  public List<CodStat> getLiDeleted() {
    if (null == liDeleted)
      return new ArrayList<>();
    return liDeleted;
  }

  /**
   * Pulisce la lista dei nodi cancellati {@link #liDeleted} della
   * {@link #radice} consegnandola a Garbage Collector
   */
  public void clearDeleted() {
    if (null != liDeleted)
      liDeleted.clear();
    liDeleted = null;
  }

  /**
   * Restituisce la lista dei nodi che verranno cancellati dalla radice della
   * struttura ad albero, se si cancella il nodo corrente. <br/>
   *
   * @return lista dei nodi che verrebbero cancellati
   */
  public List<CodStat> getPossibleDelete() {
    List<CodStat> li = new ArrayList<>();
    li.add(this);
    if (hasFigli()) {
      for (CodStat figlio : figli) {
        li.addAll(figlio.getPossibleDelete());
      }
    }
    return li;
  }

  private void iscriviACancellazione(CodStat delNo) {
    if (null == delNo)
      return;
    if (null == radice.liDeleted)
      radice.liDeleted = new ArrayList<>();
    radice.liDeleted.add(delNo);
    if (null != delNo.getFigli()) {
      for (CodStat figlio : delNo.getFigli()) {
        iscriviACancellazione(figlio);
      }
    }
    // elimino tutti i references per evitare memory leak
    delNo.setPadre(null);
    delNo.setQtaMovs(0);
    delNo.setFigli(null);
    delNo.setRadice(null);
    delNo.setAvere(null);
    delNo.setDare(null);
  }

  public static String normalizza(String pszCod) {
    if (null == pszCod || pszCod.isEmpty())
      return null;
    List<Integer> li = Utils.stringToIntArray(pszCod, ".");
    return Utils.arrayToString(li, ".");
  }

  /**
   * Sposta il nodo <code>nodoDa</code> dai figli del suo padre ai figli del
   * nodo <code>padreA</code><br/>
   * Ricorsivamente indietro aggiorna i totali di dare/avere dei padri<br/>
   * Ricorsivamente in avanti aggiorna il codice dei figli del nodo spostato
   *
   * @param nodoDa
   *          il nodo da spostare
   * @param padreA
   *          il nuovo padre del nodo da spostare
   */
  public void spostaNodo(CodStat nodoDa, CodStat padreA) {
    if (null == nodoDa || null == padreA) {
      s_log.error("spostaNodo: nodoDa o nodoA nullo");
      return;
    }
    if (nodoDa.equals(padreA)) {
      s_log.error("spostaNodo: nodoDa e nodoA sono lo stesso nodo");
      return;
    }
    // 1) rimuovo il nodoDa dai figli del padre
    CodStat padre = nodoDa.getPadre();
    if (null != padre && null != padre.getFigli()) {
      padre.subtractAvere(nodoDa.getAvere());
      padre.subtractDare(nodoDa.getDare());
      padre.getFigli().remove(nodoDa);
    }
    // 2) aggiungo il nodoDa ai figli del destinatario padreA
    padreA.addFiglio(nodoDa);
    padreA.addDare(nodoDa.getDare());
    padreA.addAvere(nodoDa.getAvere());
    // 3) setto il *nuovo* padre del nodoDa
    nodoDa.setPadre(padreA);
    // 4) aggiorno il codice del nodoDa e dei suoi figli
    nodoDa.ricalibraCodice();
  }

  public CodStat addDare(double bd) {
    return addDare(BigDecimal.valueOf(bd));
  }

  public CodStat addDare(BigDecimal bd) {
    if (null == bd)
      return this;
    if (null == dare)
      dare = BigDecimal.ZERO;
    dare = dare.add(bd);
    if (null != padre)
      padre.addDare(bd);
    return this;
  }

  private void subtractDare(BigDecimal bd) {
    if (null == bd)
      return;
    if (null == dare)
      dare = BigDecimal.ZERO;
    dare = dare.subtract(bd);
    if (null != padre)
      padre.subtractDare(bd);
  }

  public CodStat addAvere(double bd) {
    return addAvere(BigDecimal.valueOf(bd));
  }

  public CodStat addAvere(BigDecimal bd) {
    if (null == bd)
      return this;
    if (null == avere)
      avere = BigDecimal.ZERO;
    avere = avere.add(bd);
    if (null != padre)
      padre.addAvere(bd);
    return this;
  }

  private CodStat subtractAvere(BigDecimal bd) {
    if (null == bd)
      return this;
    if (null == avere)
      avere = BigDecimal.ZERO;
    avere = avere.subtract(bd);
    if (null != padre)
      padre.subtractAvere(bd);
    return this;
  }

  public CodStat addImporto(double dare, double avere) {
    addDare(dare);
    addAvere(avere);
    return this;
  }

  public CodStat addImporto(String szCds, Number dare, Number avere) {
    double dblDare = null != dare ? dare.doubleValue() : 0.;
    double dblAvere = null != avere ? avere.doubleValue() : 0.;
    return addImporto(szCds, dblDare, dblAvere);
  }

  public CodStat addImporto(String szCds, double dare, double avere) {
    CodStat cds = find(szCds);
    if (null == cds) {
      s_log.error("addImporto: non trovo il CodStat = {}", szCds);
      return null;
    }
    cds.addDare(dare);
    cds.addAvere(avere);
    return cds;
  }

  public BigDecimal getSaldo() {
    BigDecimal bdDare = null != dare ? dare : BigDecimal.ZERO;
    BigDecimal bdAvere = null != avere ? avere : BigDecimal.ZERO;
    return bdAvere.subtract(bdDare);
  }

  public void clearTotale() {
    dare = BigDecimal.ZERO;
    avere = BigDecimal.ZERO;
    if (hasFigli()) {
      for (CodStat figlio : figli) {
        figlio.clearTotale();
      }
    }
  }

  public void clearMatched() {
    setMatched(false);
    if (hasFigli()) {
      for (CodStat figlio : figli) {
        figlio.clearMatched();
      }
    }
  }

  /**
   * Cerca da questo nodo in poi (di solito {@link #radice}) alla ricerca di
   * quella stringa di descrizione (anche parziale) che matcha con
   * {@link #descr}.<br/>
   * Ogni nodo che matcha con la stringa fornita viene marcato con
   * {@link #matched} = true
   *
   * @param psz
   *          descrizione da ricercare (anche parziale)
   */
  public void searchMatched(String psz) {
    if (null == psz || psz.isEmpty())
      return;
    matchDescr(psz);
    if (hasFigli()) {
      for (CodStat figlio : figli) {
        figlio.searchMatched(psz);
      }
    }
  }

  public int getSize() {
    int size = 1;
    if (hasFigli())
      for (CodStat figlio : figli)
        size += figlio.getSize();
    return size;
  }

  public boolean isValid() {
    if ( !Utils.isValue(codice) || Utils.parseDouble(codice) == 0 || !Utils.isValue(descr))
      return false;
    return true;
  }

  public CodStat importFrom(Path pthCodStat) {
    clear();
    String szExt = Utils.getFileExtention(pthCodStat);
    int qtaRec = -1;
    switch (szExt) {
      case ".xls":
      case ".xlsx":
        qtaRec = importFromExcel(pthCodStat.toString());
        s_log.debug("Da File Excel CodStats \"{}\" letti {} recs", pthCodStat, qtaRec);
        break;
      case ".csv":
        qtaRec = importFromCsv(pthCodStat.toString());
        s_log.debug("Da File CSV CodStats \"{}\" letti {} recs", pthCodStat, qtaRec);
        break;
      default:
        s_log.error("importFrom: estensione file non supportata: {}", szExt);
        break;
    }
    return this;
  }

  /**
   * Lanciato dalla {@link #radice} per leggere/caricare un albero di codici
   * statistici da un file Excel. Il file deve avere due colonne:
   * {@link COL_CODICE} e {@link COL_DESCR}. Il codice deve essere in formato
   * ATECO, es: "01.02.03"
   *
   * @param string
   *          codice del nodo da cercare, es: "01.02.03"
   * @return il nodo trovato, o null se non esiste
   */
  public int importFromExcel(String cszExcelCodstat) {
    try (Dataset dts = new Dataset()) {
      dts.readexcel(Paths.get(cszExcelCodstat));
      for (DtsRow row : dts.getRighe()) {
        String szCod = (String) row.get(COL_CODICE);
        String szDescr = (String) row.get(COL_DESCR);
        addNodo(szDescr, szCod);
      }
    } catch (IOException e) {
      s_log.error("Errore lettura \"{}\", errore:{}", cszExcelCodstat, e.getMessage(), e);
    }
    return getSize();
  }

  /**
   * Lanciato dalla {@link #radice} per leggere/caricare un albero di codici
   * statistici da un file CSV. Il file deve avere due colonne:
   * {@link COL_CODICE} e {@link COL_DESCR}. Il codice deve essere in formato
   * ATECO, es: "01.02.03"
   *
   * @param string
   *          codice del nodo da cercare, es: "01.02.03"
   * @return il nodo trovato, o null se non esiste
   */
  public int importFromCsv(String cszCSVCodstat) {
    try (Dataset dts = new Dataset()) {
      dts.setCsvdelim(";");
      dts.setCsvBlankOnZero(true);
      dts.readcsv(Paths.get(cszCSVCodstat));
      for (DtsRow row : dts.getRighe()) {
        String szCod = row.getString(COL_CODICE);
        String szDescr = (String) row.get(COL_DESCR);
        addNodo(szDescr, szCod);
      }
    } catch (IOException | CsvException e) {
      s_log.error("Errore lettura \"{}\", errore:{}", cszCSVCodstat, e.getMessage(), e);
    }
    return getSize();
  }

  public void exportToCsv(String cszFileCodstatOut) throws DatasetException {
    try (Dataset dts = new Dataset()) {
      dts.setCsvdelim(";");
      dts.setCsvBlankOnZero(false);
      List<CodStat> liCds = toList();
      dts.addCol(COL_CODICE, SqlTypes.VARCHAR);
      dts.addCol(COL_DESCR, SqlTypes.VARCHAR);
      dts.addCol(COL_DARE, SqlTypes.VARCHAR);
      dts.addCol(COL_AVERE, SqlTypes.VARCHAR);
      liCds.stream().forEach(cds -> {
        DtsRow row = new DtsRow(dts);
        String szCod = cds.getCodice();
        String szDesc = cds.getDescr();
        String szDare = Utils.formatImporto(cds.getDare());
        String szAvere = Utils.formatImporto(cds.getAvere());
        if (Utils.isValue(szCod) && Utils.parseDouble(szCod) != 0) {
          row.set(COL_CODICE, szCod);
          row.set(COL_DESCR, szDesc);
          row.set(COL_DARE, szDare);
          row.set(COL_AVERE, szAvere);
          dts.addRow(row);
        }
      });
      dts.savecsv(Paths.get(cszFileCodstatOut));
    } catch (IOException e) {
      s_log.error("Errore lettura \"{}\", errore:{}", cszFileCodstatOut, e.getMessage(), e);
    }
  }

  public List<CodStat> toList() {
    return toList(null);
  }

  /**
   * Crea una lista di tutti i nodi dell'albero a partire dalla {@link #radice}
   * e se la #szMatch != null aggiunge quel nodo <b>solo se</b>
   * {@link #matchDescr(String)} restituisce true altrimenti li aggiunge tutti.
   *
   * @param szMatch
   * @return
   */
  public List<CodStat> toList(String szMatch) {
    List<CodStat> ret = new ArrayList<>();
    walkTree(ret, szMatch);
    return ret;
  }

  private void walkTree(List<CodStat> liret, String szMatch) {
    if (null == szMatch || matchDescr(szMatch))
      liret.add(this);

    if (getSize() > 1) {
      for (CodStat figlio : figli) {
        figlio.walkTree(liret, szMatch);
      }
    }
  }

  /**
   * Ricostruisce il codice del nodo corrente (dopo una move) partendo dal padre
   * e aggiorna il codice dei figli ricorsivamente
   */
  private void ricalibraCodice() {
    StringBuilder sb = new StringBuilder();
    // 1) ricostruisco il codice del nodo corrente partendo dal padre
    if (null != padre)
      sb.append(padre.getCodice()).append(".");
    sb.append(String.format("%02d", nodNum));
    setCodice(sb.toString());
    setLivello(calcolaLivello());
    // 2) aggiorno il codice dei figli ricorsivamente
    if (hasFigli()) {
      for (CodStat figlio : figli) {
        figlio.ricalibraCodice();
      }
    }

  }

  private int calcolaLivello() {
    int ret = 0;
    if (null != padre)
      ret = calcolaLivello(0);
    return ret;
  }

  private int calcolaLivello(int count) {
    int ret = padre == null ? count : padre.calcolaLivello(count + 1);
    return ret;
  }

  @Override
  public int compareTo(CodStat o) {
    return this.codice.compareTo(o.codice);
  }

  @Override
  public String toString() {
    if ( !Utils.isValue(codice))
      return String.format("%s", descr);
    String szPadre = "";
    if (null != padre && padre == radice)
      szPadre = radice.descr;
    else
      szPadre = null != padre ? padre.getCodice() : "";
    return String.format("%s%-20s [id=%d,L=%d,padre=%s] descr=%s", //
        "  ".repeat(livello) //
        , codice //
        , idCodStat //
        , livello //
        , szPadre //
        , descr);
  }

  public String toTreeString() {
    StringBuilder sb = new StringBuilder();
    qtaStringRows = 0;
    toTreeString(sb);
    return sb.toString();
  }

  private void toTreeString(StringBuilder sb) {
    sb.append(toString()).append("\n");
    if (maxStringRows > 0 && qtaStringRows++ > maxStringRows) {
      sb.append("... (omissis) ...\n");
      return;
    }
    if (hasFigli()) {
      for (CodStat figlio : figli) {
        figlio.toTreeString(sb);
      }
    }

  }

  @Override
  public CodStat clone() {
    CodStat cds = new CodStat(codice, descr);
    cds.setIdCodStat(idCodStat);
    cds.setNodNum(nodNum);
    cds.setLivello(livello);
    cds.setPadre(padre);
    cds.setQtaMovs(qtaMovs);
    cds.setDare(dare);
    cds.setAvere(avere);
    cds.setRadice(radice);
    if (hasFigli()) {
      for (CodStat figlio : figli) {
        CodStat f = figlio.clone();
        f.setPadre(cds);
        cds.addFiglio(f);
      }
    }
    return cds;
  }

}
