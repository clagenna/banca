package prova.stat2;

import java.math.BigDecimal;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import lombok.Data;
import lombok.Setter;
import sm.clagenna.stdcla.utils.Utils;

@Data
public class CdStat2 implements Comparable<CdStat2>, Cloneable {
  private static final Logger s_log           = LogManager.getLogger(CdStat2.class);
  public static final String  CSZ_COD_RADICE  = "00";
  public static final String  CSZ_DESC_RADICE = "<Radice>";
  @Setter
  private static int          maxStringRows   = 60;

  private int                nodNum;
  private String             codice;
  private int                livello;
  private String             descr;
  private BigDecimal         dare;
  private BigDecimal         avere;
  private CdStat2            radice;
  private CdStat2            padre;
  private SortedSet<CdStat2> figli;
  private int                qtaStringRows;

  CdStat2() {
    nodNum = 0;
    livello = 0;
    codice = CSZ_COD_RADICE;
    descr = CSZ_DESC_RADICE;
    radice = this;
    padre = null;
    figli = new TreeSet<>();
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
  public CdStat2 addNodo(String pszDescr, String pszCod) {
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
  public CdStat2 addNodo(String pszDescr, Integer... arrcd) {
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
  public CdStat2 addNodo(String pszDescr, List<Integer> arrcd) {
    if (null == arrcd || arrcd.size() == 0) {
      s_log.error("addNodo: codice nullo o vuoto, descr: {}", pszDescr);
      return null;
    }
    // 1) partendo dalla radice, in scendo verso il nodo da aggiungere, creando i nodi intermedi se non esistono
    int i = 0;
    CdStat2 pdr = radice;
    for (int inod : arrcd) {
      if (inod < 0) {
        s_log.error("addNodo: codice negativo, descr: {}, arrcd: {}", pszDescr, Utils.arrayToString(arrcd, "."));
        return null;
      }
      // 2) cerco il nodo genitore, se non esiste lo creo
      String szCodice = Utils.arrayToString(arrcd.subList(0, ++i), ".");
      // 2) cerco il nodo corrente tra i figli del padre
      CdStat2 found = null;
      if (null != pdr && null != pdr.getFigli()) {
        found = pdr.getFigli() //
            .stream() //
            .filter(n -> n.getCodice().equals(szCodice)) //
            .findFirst()//
            .orElse(null);
      }
      if (null == found) {
        // 3) se non esiste, lo creo e lo aggiungo ai figli del padre
        found = new CdStat2();
        found.setNodNum(inod);
        found.setLivello(i);
        found.setCodice(szCodice);
        found.setDescr("++Nodo++ : " + szCodice);
        found.setPadre(pdr);
        found.setRadice(radice);
        pdr.addFiglo(found);
      }
      pdr = found;
    }
    pdr.setDescr(pszDescr);
    return pdr;
  }

  private void addFiglo(CdStat2 newFiglio) {
    // 1) verifico che sia presente il Set dei figli, se non lo è lo creo
    if (null == figli)
      figli = new TreeSet<>();
    // 2) verifico che non esista già un figlio con lo stesso codice
    CdStat2 found = figli.stream() //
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
        for (CdStat2 f : figli) {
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
  public CdStat2 find(String pszCod) {
    if (null == pszCod || pszCod.isEmpty())
      return null;
    String szCod = CdStat2.normalizza(pszCod.trim());
    if (szCod.equals(codice))
      return this;
    if (null != figli) {
      for (CdStat2 figlio : figli) {
        CdStat2 found = figlio.find(pszCod);
        if (null != found)
          return found;
      }
    }
    return null;
  }

  public static String normalizza(String pszCod) {
    if (null == pszCod || pszCod.isEmpty())
      return null;
    List<Integer> li = Utils.stringToIntArray(pszCod, ".");
    return Utils.arrayToString(li, ".");
  }

  public void spostaNodo(CdStat2 nodoDa, CdStat2 padreA) {
    if (null == nodoDa || null == padreA) {
      s_log.error("spostaNodo: nodoDa o nodoA nullo");
      return;
    }
    if (nodoDa.equals(padreA)) {
      s_log.error("spostaNodo: nodoDa e nodoA sono lo stesso nodo");
      return;
    }
    // 1) rimuovo il nodoDa dai figli del padre
    CdStat2 padre = nodoDa.getPadre();
    if (null != padre && null != padre.getFigli()) {
      padre.subtractAvere(nodoDa.getAvere());
      padre.subtractDare(nodoDa.getDare());
      padre.getFigli().remove(nodoDa);
    }
    // 2) aggiungo il nodoDa ai figli del destinatario padreA
    padreA.addFiglo(nodoDa);
    padreA.addDare(nodoDa.getDare());
    padreA.addAvere(nodoDa.getAvere());
    // 3) setto il *nuovo* padre del nodoDa
    nodoDa.setPadre(padreA);
    // 4) aggiorno il codice del nodoDa e dei suoi figli
    nodoDa.ricalibraCodice();
  }

  public CdStat2 addDare(double bd) {
    return addDare(BigDecimal.valueOf(bd));
  }

  public CdStat2 addDare(BigDecimal bd) {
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

  public CdStat2 addAvere(double bd) {
    return addAvere(BigDecimal.valueOf(bd));
  }

  public CdStat2 addAvere(BigDecimal bd) {
    if (null == bd)
      return this;
    if (null == avere)
      avere = BigDecimal.ZERO;
    avere = avere.add(bd);
    if (null != padre)
      padre.addAvere(bd);
    return this;
  }

  private CdStat2 subtractAvere(BigDecimal bd) {
    if (null == bd)
      return this;
    if (null == avere)
      avere = BigDecimal.ZERO;
    avere = avere.subtract(bd);
    if (null != padre)
      padre.subtractAvere(bd);
    return this;
  }

  public CdStat2 addImporto(double dare, double avere) {
    addDare(dare);
    addAvere(avere);
    return this;
  }
  
  public BigDecimal getSaldo() {
    BigDecimal bdDare = null != dare ? dare : BigDecimal.ZERO;
    BigDecimal bdAvere = null != avere ? avere : BigDecimal.ZERO;
    return bdDare.subtract(bdAvere);
  }

  private void ricalibraCodice() {
    StringBuilder sb = new StringBuilder();
    // 1) ricostruisco il codice del nodo corrente partendo dal padre
    if (null != padre)
      sb.append(padre.getCodice()).append(".");
    sb.append(String.format("%02d", nodNum));
    setCodice(sb.toString());
    setLivello(calcolaLivello());
    // 2) aggiorno il codice dei figli ricorsivamente
    if (null != figli) {
      for (CdStat2 figlio : figli) {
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
  public int compareTo(CdStat2 o) {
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
    return String.format("%s%-20s [L=%d,padre=%s] descr=%s", //
        "  ".repeat(livello) //
        , codice //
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
    if (null != figli) {
      for (CdStat2 figlio : figli) {
        figlio.toTreeString(sb);
      }
    }

  }
}
