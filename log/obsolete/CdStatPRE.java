package prova.stat2;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import lombok.Data;
import sm.clagenna.stdcla.utils.Utils;

@Data
class CdStatPRE implements Comparable<CdStatPRE>, Cloneable {
  private static final Logger s_log = LogManager.getLogger(CdStatPRE.class);

  private String        codice;
  private String        descr;
  private List<Integer> cods;
  private CdStatPRE        padre;
  private Set<CdStatPRE>   figli;

  CdStatPRE() {
    codice = "0.";
    cods = new ArrayList<>();
    cods.add(0);
    descr = "Radice";
    padre = null;
    init();
  }

  CdStatPRE(int... valore) {
    assign(valore);
    init();
  }

  CdStatPRE(String pDescr, int... valore) {
    descr = pDescr;
    assign(valore);
    init();
  }

  CdStatPRE(String pDescr, List<Integer> valore) {
    descr = pDescr;
    assign(valore);
    init();
  }

  CdStatPRE(String pCodice, String pDescr) {
    codice = pCodice;
    descr = pDescr;
    cods = Utils.stringToIntArray(pCodice, ".");
    init();
  }

  private void init() {
    codice = Utils.arrayToString(cods, ".");
    if (null == descr)
      descr = "Nodo - " + codice;
    figli = null;
  }

  public void assign(int... valore) {
    cods = new ArrayList<>();
    for (int i : valore) {
      if (i <= 0)
        break;
      cods.add(i);
    }
  }

  public void assign(List<Integer> valore) {
    cods = new ArrayList<>();
    cods.addAll(valore);
  }

  public int getLivello() {
    if (cods.size() == 1 && cods.get(0) == 0)
      return 0;
    return cods.size();
  }

  public List<Integer> getPadreCods() {
    List<Integer> liCods = new ArrayList<>();
    if (getLivello() <= 1)
      return liCods;
    int nl = this.getLivello() - 1;
    if (nl > 0 && nl < cods.size())
      liCods.addAll(cods.subList(0, this.getLivello() - 1));
    return liCods;
  }

  public void addNodo(CdStatPRE nodo) {
    // 1)  verifico che il nodo sia congruo e di parentela corretta
    if (null == nodo)
      return;
    String szMsg = null;
    if (nodo.getLivello() <= this.getLivello()) {
      szMsg = String.format("Nodo da aggiungere \"%s\" ha livello piu basso del mio: \"%s\"", nodo.getCodice(), getCodice());
      s_log.error(szMsg);
      throw new IllegalArgumentException(szMsg);
    }
    // 2) verifico se può essere figlio diretto, altrimenti lo passo al figlio corretto
    // solo Radice accetta tutti codici, gli altri devono essere figli diretti
    if (getLivello() != 0) {
      // verifico che il "codice" tagliato al livello del nodo corrente sia uguale al "codice" del nodo corrente
      String presuntoCodMio = Utils.arrayToString(nodo.getCods().subList(0, this.getLivello()), ".");
      if ( !presuntoCodMio.equals(getCodice())) {
        szMsg = String.format("Nodo da aggiungere \"%s\" non puo' essere mio figlio: \"%s\"", nodo.getCodice(), getCodice());
        s_log.error(szMsg);
        throw new IllegalArgumentException(szMsg);
      }
    }
    // 3) ora posso avere figli :-))
    if (null == figli)
      figli = new TreeSet<>();
    // 4) c'è un solo grado si differenza, allora e' figlio mio
    if (nodo.getLivello() == this.getLivello() + 1) {
      figli.add(nodo);
      return;
    }
    // 5) discendo la gerarchia per trovare il figlio piu basso
    String mioProssimoFiglio = Utils.arrayToString(nodo.getCods().subList(0, this.getLivello() + 1), ".");
    CdStatPRE figlio = find(mioProssimoFiglio);
    if (null == figlio) {
      figlio = new CdStatPRE(nodo.getCods().subList(0, this.getLivello() + 1).stream().mapToInt(Integer::intValue).toArray());
      figlio = new CdStatPRE(mioProssimoFiglio, "*no nodo*");
      figli.add(figlio);
    }
    figlio.addNodo(nodo);
  }

  // FIXME: da completare con l'inclusione della ROOT
  public void spostaNodo(CdStatPRE nodoDa, CdStatPRE nodoA) {
    @SuppressWarnings("unused") String szMsg = null;
    List<Integer> codsRisult = new ArrayList<Integer>();
    List<Integer> codsDa = nodoDa.getCods();
    List<Integer> codsDaPadre = nodoDa.getPadreCods();
    // List<Integer> codsAPadre = getPadreCods();
    codsRisult.addAll(cods);
    int n1 = codsDaPadre.size();
    int n2 = codsDa.size() - 1;
    if (n1 < n2)
      codsRisult.addAll(nodoDa.getCods().subList(n1, n2));
    System.out.printf(String.format("Sposto nodo \"%s\" in \"%s\" -> \"%s\"", //
        nodoDa.getCodice(), //
        getCodice(), //
        Utils.arrayToString(codsRisult, ".")));
  }

  public CdStatPRE find(String pCodice) {
    if (null == pCodice || pCodice.isBlank())
      return null;
    CdStatPRE cds = new CdStatPRE(pCodice, "*no nodo*");
    return find(cds);
  }

  public CdStatPRE find(CdStatPRE cds) {
    if (null == cds)
      return null;
    if (this.equals(cds))
      return this;
    if (null == figli)
      return null;
    CdStatPRE trov = null;
    for (CdStatPRE lcd : figli) {
      trov = lcd.find(cds);
      if (null != trov)
        return trov;
    }
    return null;
  }

  @Override
  public String toString() {
    String szTab = "";
    StringBuilder sb = new StringBuilder();
    toString(sb, szTab);
    return sb.toString();
  }

  public StringBuilder toString(StringBuilder psb, String pTab) {
    if (psb.length() > 0)
      psb.append("\n");
    psb.append(String.format("%s%-20s  %s", pTab, codice, descr));
    if (null != figli) {
      String szTab = pTab + "  ";
      for (CdStatPRE f : figli) {
        f.toString(psb, szTab);
      }
    }
    return psb;
  }

  @Override
  public int hashCode() {
    if (codice == null)
      return 0;
    return codice.hashCode();
  }

  @Override
  public boolean equals(Object obj) {
    if (this == obj)
      return true;
    if (obj == null || getClass() != obj.getClass())
      return false;
    CdStatPRE other = (CdStatPRE) obj;
    return codice.equals(other.codice);
  }

  @Override
  public int compareTo(CdStatPRE o) {
    // la radice è sempre minore di tutti gli altri
    if (cods.size() == 1 && cods.get(0) == 0)
      return -1;
    // se i codici sono uguali, confronto il codice stringa
    if (cods.size() == o.getCods().size())
      return codice.compareTo(o.getCodice());
    // confronto il minimo dei due codici
    int min = Math.min(cods.size(), o.getCods().size());
    for (int i = 0; i < min; i++) {
      if (cods.get(i) < o.getCods().get(i))
        return -1;
      if (cods.get(i) > o.getCods().get(i))
        return 1;
    }
    return 0;
  }

  @Override
  public Object clone() throws CloneNotSupportedException {
    CdStatPRE cloned = new CdStatPRE(descr, cods);
    if (this.figli != null) {
      //      figli.forEach(f -> {
      //        try {
      //          cloned.addNodo((CdStatPRE) f.clone());
      //        } catch (CloneNotSupportedException e) {
      //          e.printStackTrace();
      //        }
      //      });
      for (CdStatPRE figlio : this.figli)
        cloned.addNodo((CdStatPRE) figlio.clone());
    }
    return cloned;
  }

}
