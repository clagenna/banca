package sm.clagenna.banca.dati;

import java.io.IOException;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.opencsv.exceptions.CsvException;

import lombok.Getter;
import lombok.Setter;
import sm.clagenna.banca.dati.cds.CodStat;
import sm.clagenna.banca.sql.SqlGest;
import sm.clagenna.banca.sql.SqlGestFactory;
import sm.clagenna.stdcla.sql.DBConn;
import sm.clagenna.stdcla.sql.Dataset;
import sm.clagenna.stdcla.sql.DtsRow;
import sm.clagenna.stdcla.utils.Utils;

public class TreeCodStatOLD {
  private static final Logger        s_log = LogManager.getLogger(TreeCodStatOLD.class);

  @Getter @Setter
  private Path                 fileCodStats;
  @Getter @Setter
  private CodStat              root;
  @Getter @Setter
  private String               codStat;
  private DataModel            model;
  @Getter
  private Map<String, CodStat> mapCodStat;
  private DBConn               dbConn;
  @Getter
  private SqlGest              sqlGest;

  public TreeCodStatOLD() {
    init();
  }

  public TreeCodStatOLD(CodStat p_no) {
    init();
    root = p_no;
  }

  private void init() {
    clear();
    model = DataModel.getInst();
    if (null == model)
      return;
    dbConn = model.getDbConn();
    sqlGest = (SqlGest) SqlGestFactory.get(dbConn.getServerId());
    sqlGest.setDbconn(dbConn);
  }

  public CodStat readTreeCodStats(Path pthCodStat) {
    clear();
    setFileCodStats(pthCodStat);
    try (Dataset dts = new Dataset()) {
      // dts.setCsvdelim(";");
      dts.setCsvBlankOnZero(true);

      int qta = -1;
      String szExt = Utils.getFileExtention(pthCodStat);
      switch (szExt) {
        case ".xls":
        case ".xlsx":
          dts.readexcel(pthCodStat);
          qta = dts.size();
          break;
        case ".csv":
          qta = dts.readcsv(pthCodStat).size();
          break;
      }
      s_log.debug("Rec da File CodStats \"{}\" letti {} recs", pthCodStat, qta);
      int qtaRecs = sqlGest.deleteAllCodStats();
      if (qtaRecs < 0) {
        s_log.error("Errore in cancellazione di tutti codici statistici!, esco dall'import!");
        return root;
      }
      // System.out.printf("QtaCols:%d\n%s\n", dts.getColumns().size(), dts.getColumns());
      // System.out.println(dts.toString());
      for (DtsRow row : dts.getRighe()) {
        CodStat cds = translate(row.get("cat1"), row.get("cat2"), row.get("cat3"));
        cds.setDescr((String) row.get("descrizione"));
        add(cds);
        // System.out.printf("%-10s\t%s\n", cds.getCodice(), cds.getDescr());
      }
      sqlGest.insAllCodStats(new ArrayList<CodStat>(mapCodStat.values()));
    } catch (IOException | CsvException e) {
      s_log.error("Errore lettura \"{}\", errore:{}", pthCodStat.toString(), e.getMessage(), e);
    }
    return root;
  }
//
//  private CodStat translate(Object ob1, Object ob2, Object ob3) {
//    CodStat cds = new CodStat();
//    if (Utils.isValue(ob1)) {
//      cds.assign((int) ob1, 0, 0);
//      return cds;
//    }
//    if (Utils.isValue(ob2) && (Double) ob2 != 0) {
//      Double dbl = (Double) ob2;
//      String cat2 = fmt.format(dbl).replace('.', ',');
//      String arr[] = cat2.split(",");
//      cds.assign(Integer.parseInt(arr[0]), Integer.parseInt(arr[1]), 0);
//      return cds;
//    }
//    String arr[] = ((String) ob3).split("\\.");
//    cds.assign(Integer.parseInt(arr[0]), Integer.parseInt(arr[1]), Integer.parseInt(arr[2]));
//    return cds;
//  }

  public CodStat readTreeCodStats() {
    if (null != root)
      root.clear();
    mapCodStat = new TreeMap<String, CodStat>(String.CASE_INSENSITIVE_ORDER);
    List<CodStat> liCodStats = sqlGest.getListCodStat();
    for (CodStat cdst : liCodStats) {
      add(cdst);
    }
    s_log.debug("TreeCodStatOLD: added {} nodes", liCodStats.size());
    return root;
  }

  public void add(CodStat p_cds) {
    // System.out.printf("\n---------- %s -----------\n", p_cds.getCodice());
    if (null == mapCodStat)
      mapCodStat = new TreeMap<String, CodStat>(String.CASE_INSENSITIVE_ORDER);
    CodStat start = root;
    // provo a risalire l'albero alla ricerca del nonno, del padre e del figlio, se non esistono li creo
    for (int liv = 1; liv <= p_cds.getLivello() || liv <= 3; liv++) {
      CodStat codAntenato = p_cds.getCodice(liv);
      CodStat nonnoPadre = start.find(codAntenato);
      if (null == nonnoPadre) {
        // non ho l'antenato nel tree, lo creo e lo aggiungo al padre
        start.add(codAntenato);
        mapCodStat.put(codAntenato.getCodice(), codAntenato);
        if (liv == p_cds.getLivello())
          break;
      } else if (nonnoPadre.equals(p_cds)) {
        // il nodo che sto aggiungendo esiste già, lo aggiorno !
        nonnoPadre.assign(p_cds);
        mapCodStat.put(nonnoPadre.getCodice(), nonnoPadre);
        codAntenato = nonnoPadre;
        break;
      } else
        codAntenato = nonnoPadre;
      // aggiorno la base di partenza per la ricerca del prossimo antenato
      start = codAntenato;
    }
  }

  public void delete(CodStat cds) {
    CodStat lcd = find(cds.getCodice());
    if (null == lcd)
      lcd = find(cds.getIdCodStat());
    if (null != lcd) {
      CodStat padre = lcd.getFather();
      if (null != padre)
        padre.delete(lcd);
    }
  }

  /**
   * Restituisce il nodo della tree che ha il codice statistico uguale (o
   * quasi!) a quello passato come parametro (viene passato il parser di codice
   * statistico prima).
   *
   * @param string
   *          Codice statistico da cercare
   *
   * @return Il nodo della tree che ha il codice statistico uguale a quello
   *         passato come parametro.
   */
  public CodStat find(String string) {
    if (null == root || null == mapCodStat)
      return null;
    CodStat cosa = CodStat.parse(string);
    if (null == cosa)
      return null;
    var cds = mapCodStat.get(cosa.getCodice());
    return cds;
  }

  public CodStat find(int idCodStat) {
    if (null == root || null == mapCodStat)
      return null;
    List<CodStat> pv = mapCodStat.values().stream().filter(c -> c.getIdCodStat() == idCodStat).collect(Collectors.toList());
    if (null != pv && pv.size() > 0)
      return pv.get(0);
    return null;
  }

  public CodStat findFirstFreeCode(CodStat cds) {
    CodStat ret = null;
    if (null == cds)
      return ret;
    ret = new CodStat();
    ret.assign(cds.getCod1(), cds.getCod2(), 0);
    CodStat padre = cds.find(ret);
    if (null == padre)
      return padre;
    int nMaxFiglio = 0;
    int indxCod = padre.getCod2() == 0 ? 2 : 3;
    for (CodStat no : padre.getFigli()) {
      switch (indxCod) {
        case 2:
          nMaxFiglio = Math.max(nMaxFiglio, no.getCod2());
          break;
        case 3:
          nMaxFiglio = Math.max(nMaxFiglio, no.getCod3());
          break;
        default:
          continue;
      }
    }
    if (indxCod == 2)
      ret.assign(padre.getCod1(), nMaxFiglio + 1, 0);
    else
      ret.assign(padre.getCod1(), padre.getCod2(), nMaxFiglio + 1);
    ret.setFather(padre);
    return ret;
  }

  public void clear() {
    if (null != mapCodStat)
      mapCodStat.clear();
    mapCodStat = null;
    root = new CodStat();
    root.assign(0, 0, 0);
    root.setDescr("Radice");
  }

  /**
   * Pulisce i totali di tutti i nodi della tree dei CodStat. Serve per
   * ricalcolare i totali dopo aver modificato i movimenti.
   */
  public void clearTotali() {
    if (null == root)
      return;
    root.clearTotali();
  }

  /**
   * Restituisce la lista dei nodi della tree che hanno (anche in parte) la
   * descrizione uguale a quella passata come parametro.
   *
   * @param p_descr
   *          Descrizione statistica da cercare
   * @return La lista dei nodi della tree che hanno la descrizion statistica a
   *         quello passato come parametro.
   */
  public List<CodStat> getList(String p_descr) {
    List<CodStat> li = null;
    if (null == root)
      return li;
    li = root.getList(p_descr);
    return li;
  }

  public void updateCodStat(CodStat cdsCurr, boolean bUpdDB) {
    if (null == cdsCurr)
      return;
    // codstats.setProperty(cdsCurr.getCodice(), cdsCurr.getDescr());
    if (sqlGest.existCodStat(cdsCurr))
      sqlGest.updadetCodStat(cdsCurr);
    else
      sqlGest.insertCodStat(cdsCurr);
  }

  //  @Deprecated
  //  public void saveAll() {
  //    codstats.salvaSuProperties();
  //    if (null != datac)
  //      datac.firePropertyChange(DataController.EVT_FILECODSTATS, "*null*", fileCodStats.toString());
  // s_log.info("Salvato il file Codici Statistici {}", codstats.getPropertyFile().toString());
  //  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    if (null == root)
      return "*null tree*";
    for (CodStat cds : root.toList()) {
      sb.append(cds.toExpanded()).append("\n");
    }
    return sb.toString();
  }

  public StringBuilder printAll(StringBuilder sb) {
    if (null == root)
      return sb;
    return root.printAll(sb);
  }

}
