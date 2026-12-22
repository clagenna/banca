package sm.clagenna.banca.dati;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.io.File;
import java.math.BigDecimal;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javafx.application.Application.Parameters;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.TreeItem;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import sm.clagenna.banca.dati.cds.CodStat;
import sm.clagenna.banca.dati.csv.CsvFileContainer;
import sm.clagenna.banca.dati.strt.StartOptions;
import sm.clagenna.banca.javafx.EColsTableView;
import sm.clagenna.banca.sql.ESqlFiltri;
import sm.clagenna.banca.sql.ISQLGest;
import sm.clagenna.banca.sql.SqlGest;
import sm.clagenna.banca.sql.SqlGestFactory;
import sm.clagenna.stdcla.javafx.IStartApp;
import sm.clagenna.stdcla.javafx.MessageDialog;
import sm.clagenna.stdcla.sql.DBConn;
import sm.clagenna.stdcla.sql.DBConnFactory;
import sm.clagenna.stdcla.utils.AppProperties;
import sm.clagenna.stdcla.utils.Utils;

@Data
public class DataModel implements IStartApp, PropertyChangeListener {
  private static final Logger s_log = LogManager.getLogger(DataModel.class);

  private static DataModel inst;
  @Getter @Setter
  private static boolean   junit = false;

  private StartOptions          startOptz;
  private PropertyChangeSupport propsChange;
  private Parameters            params;
  @Getter @Setter
  private String                propsFile;
  private AppProperties         props;
  private DBConn                dbConn;
  private ISQLGest              sqlgest;
  private String                skin;
  private URL                   mainCSS;
  private Scene                 padreCercaCodstat;
  /** radice del albero CodStat */
  private CodStat               radiceCds;
  private Map<String, CodStat>  mapStatCds;
  private TreeItem<CodStat>     codStatData;
  private CsvFileContainer      contCsv;
  private Path                  lastDir;
  private CardidAssoc           associd;

  // questa lo fa la dbconn.setShowStatement(true)
  //  private boolean              debugQryFilter;
  //  /** Stringa della query con i filtri applicati */
  //  private String               queryFilter;
  private boolean              overwrite;
  /** Flag dei filtri da applicare alla query */
  private int                  filtriQueryMovimenti;
  private String               codStat;
  private String               comboQuery;
  private int                  annoComp;
  private int                  qtaThreads;
  private int                  percIndov;
  private ArrayList<String>    scartaVoci;
  private boolean              doScartaDescr;
  private boolean              rilanciaApp;
  private ScartaDescr          scartaDescr;
  private List<EColsTableView> excludeCols;
  private IStartApp            mainApp;

  public DataModel() {
    if (null != inst) {
      s_log.error("New instance of Singleton DataController");
      throw new UnsupportedOperationException("DataController is Singleton!");
    }
    inst = this;
    // WARNING(?!?): [this-escape] possible 'this' escape before subclass is fully initialized
    propsChange = new PropertyChangeSupport(this);
    rilanciaApp = false;
    setFiltriQueryMovimenti(ESqlFiltri.AllSets.getFlag());
    addPropertyChangeListener(this);
  }

  public void setFiltriQueryMovimenti(int p_flags) {
    if (filtriQueryMovimenti == p_flags)
      return;
    // voglio vedere chi passa da qui !!!
    // per vedere la query effettiva: dbconn.toString(stmtSelMov)
    int oldv = filtriQueryMovimenti;
    filtriQueryMovimenti = p_flags;
    if (null != sqlgest)
      ((SqlGest) sqlgest).resetStmtExistMovimento();
    firePropertyChange(Consts.EVT_OPTZ_FILTR_CHANGE, oldv, filtriQueryMovimenti);
  }

  public static DataModel getInst() {
    return inst;
  }

  public static void resetInst() {
    if (null != inst)
      inst.closeApp(null);
    inst = null;
  }

  @Override
  public void initApp(AppProperties p_props) {
    startOptz = new StartOptions();
    startOptz.initApp(p_props);
    if (null != propsFile)
      startOptz.getCurrStrtOptz().setPropFile(Paths.get(propsFile));
    else
      propsFile = startOptz.getCurrStrtOptz().getPropFile().toAbsolutePath().toString();
    if (null == propsFile) {
      if (params != null) {
        String szProps = params.getNamed().get("props");
        if (Utils.isValue(szProps)) {
          propsFile = szProps;
        }
      } else
        propsFile = Consts.CSZ_MAIN_PROPS;
    }
    s_log.info("Parametri di lancio: props={}", propsFile);
    openProperties();
    openDb();

    contCsv = new CsvFileContainer();
    setFiltriQueryMovimenti(props.getIntProperty(Consts.PROP_FLAG_FILTRI, ESqlFiltri.AllSets.getFlag()));
    qtaThreads = props.getIntProperty(Consts.PROP_QTA_THREADS, 1);
    percIndov = props.getIntProperty(Consts.PROP_PERC_INDOV, 40);
    skin = props.getProperty(AppProperties.CSZ_PROP_SKIN);
    scartaVoci = new ArrayList<String>();
    doScartaDescr = props.getBooleanProperty(Consts.PROP_SCARTA_DESCR, false);
    String sz = props.getLastDir();
    if (Utils.isValue(sz))
      lastDir = Paths.get(sz);
    sz = props.getProperty(Consts.PROP_PROP_SCARTA);
    if (Utils.isValue(sz)) {
      String sep = ";";
      if ( !sz.contains(sep))
        sep = ",";
      scartaVoci.addAll(Arrays.asList(sz.toLowerCase().split(sep)));
    }
    scartaDescr = new ScartaDescr();
    scartaDescr.readProp(props);
    sz = props.getProperty(Consts.PROP_EXCLUDEDCOLS);
    if (null != sz && sz.length() > 0) {
      String sep = ";";
      if ( !sz.contains(sep))
        sep = ",";
      excludeCols = new ArrayList<>();

      List<String> li = Arrays.asList(sz.toLowerCase().split(sep));
      for (String coln : li)
        excludeCols.add(EColsTableView.parse(coln));
    }
    associd = new CardidAssoc();
    associd.load(props);
    if (null != dbConn.getConn())
      readCodStatData();
  }

  private void openProperties() {
    AppProperties.setSingleton(false);
    DBConnFactory.setSingleton(false);
    try {
      AppProperties.impostaMasterPassword(getClass().getSimpleName());
      if (null == propsFile)
        propsFile = Consts.CSZ_MAIN_PROPS;
      if (props == null) {
        props = new AppProperties();
        props.leggiPropertyFile(new File(propsFile), false, false);
      }
    } catch (Exception e) {
      s_log.error("Errore in  initApp.openProperties(): {}", e.getMessage(), e);
      Platform.exit();
      System.exit(1957);
    }
  }

  private void openDb() {
    if (rilanciaApp) {
      String szMsg = "Sono in attesa del rilancio del applicativo per cambio di DB !";
      s_log.warn(szMsg);
      String szM2 = szMsg
          + "<br>Controlla parametri del DataBase in menu Opzioni &#x2192; Database<br/> e <b>ri-lancia</b> l'applicazione.";
      Platform.runLater(() -> MessageDialog.messageDialog(AlertType.ERROR, szM2));
      return;
    }
    String szDbType;
    try {
      szDbType = props.getProperty(AppProperties.CSZ_PROP_DB_Type);
      // connSQL = new DBConnSQL();
      DBConnFactory conFact = new DBConnFactory();
      dbConn = conFact.get(szDbType);
      dbConn.readProperties(props);
      dbConn.doConn();
      dbConn.setShowStatement(props.getBooleanProperty(Consts.PROP_DEBUG_QRY, false));

    } catch (Exception e) {
      String szMsg = String.format("Errore apertura DB, error=%s", e.getMessage());
      s_log.error(szMsg, e);
      String szM2 = szMsg
          + "<br>Controlla parametri del DataBase in menu Opzioni &#x2192; Database<br/> e <b>ri-lancia</b> l'applicazione.";
      Platform.runLater(() -> MessageDialog.messageDialog(AlertType.ERROR, szM2));
      //      Platform.exit();
      //      System.exit(1957);
      return;
    }
    sqlgest = SqlGestFactory.get(dbConn.getServerId());
    sqlgest.setDbconn(dbConn);
  }

  public void addExcludeCol(EColsTableView p_colNam, boolean bv) {
    if (null == excludeCols)
      excludeCols = new ArrayList<>();
    if (bv) {
      System.out.println("Excl:" + p_colNam);
      if ( !excludeCols.contains(p_colNam))
        excludeCols.add(p_colNam);
    } else {
      System.out.println("Incl:" + p_colNam);
      if (excludeCols.contains(p_colNam))
        excludeCols.remove(p_colNam);
    }
  }

  /**
   * Esclude dalla vista le colonne estratte dal dataset della query
   * listMovimentiXX
   *
   * @param p_colNam
   */
  public void addExcludeCol(EColsTableView p_colNam) {
    if (null == excludeCols)
      excludeCols = new ArrayList<>();
    excludeCols.add(p_colNam);
  }

  public void mettiFiltro(ESqlFiltri tipo, Boolean bset) {
    if (bset)
      setFiltriQueryMovimenti(filtriQueryMovimenti | tipo.getFlag());
    else
      setFiltriQueryMovimenti(filtriQueryMovimenti & (ESqlFiltri.AllSets.getFlag() ^ tipo.getFlag()));
    firePropertyChange(Consts.EVT_OPTZ_FILTR_CHANGE, null, tipo);
    s_log.debug("DataController metti(cambia) Filtro(%06X)", filtriQueryMovimenti);
  }

  public void addPropertyChangeListener(PropertyChangeListener pcl) {
    if (propsChange.getPropertyChangeListeners() != null && //
        Arrays.asList(propsChange.getPropertyChangeListeners()).contains(pcl))
      return;
    propsChange.addPropertyChangeListener(pcl);
  }

  public void removePropertyChangeListener(PropertyChangeListener pcl) {
    propsChange.removePropertyChangeListener(pcl);
  }

  public void firePropertyChange(String voice, Object oldv, Object newv) {
    propsChange.firePropertyChange(voice, oldv, newv);
  }

  @Override
  public void propertyChange(PropertyChangeEvent evt) {
    String szEvtId = evt.getPropertyName();
    switch (szEvtId) {

      case Consts.EVT_DBCHANGE:
        s_log.warn("Cambio di DB, ora sono su {}", evt.getNewValue());
        openDb();
        // sono gia dentro l'evento di cambio DB, inutile rilanciare lo stesso evento
        // firePropertyChange(Consts.EVT_DBCHANGE, evt.getOldValue(), evt.getNewValue());
        break;

      //      case EVT_FILECODSTATS:
      //        String szFil = (String) evt.getNewValue();
      //        props.setProperty(CSZ_PROP_FILECODSTATS, szFil);
      //        String sz = ParseData.s_fmtDtDate.format(new Date());
      //        props.setProperty(CSZ_PROP_DATAFILECDS, sz);
      //        break;

      // FIXME lavoro sul nodo mostrato nella vista, quindi non devo rinfrescare la tree dei CodStat
      //      case Consts.EVT_DBCODSTAT_CHANGED:
      //        CodStat cdsLavoro = (CodStat) evt.getNewValue();
      //        refreshCodstatData();
      //        codStatData.setCodStat(cdsLavoro.getCodice());
      //        break;

      case Consts.EVT_TREECODSTAT_CHANGED:
        for (CodStat cds : radiceCds.toList()) {
          if (cds.isModified()) {
            salvaModifCodStat(cds);
          }
        }
        break;
    }

  }

  public Path assegnaLastDir(Path p_ld, boolean bForce) {
    if (p_ld == null)
      return p_ld;
    if ( !bForce)
      if (lastDir != null && lastDir.compareTo(p_ld) == 0)
        return lastDir;
    if ( !Files.exists(p_ld, LinkOption.NOFOLLOW_LINKS)) {
      String szMsg = String.format("Il path \"%s\" non esiste !", lastDir.toString());
      s_log.error(szMsg);
      Platform.runLater(() -> MessageDialog.messageDialog(AlertType.ERROR, szMsg));
      return p_ld;
    }
    lastDir = p_ld;
    String szFiin = lastDir.toString();
    props.setLastDir(szFiin);
    return lastDir;
  }

  /**
   * Rileggo da capo tutti i CodStat e rinfresco {@link #codStatData}
   *
   * @return
   */
  public TreeItem<CodStat> readCodStatData() {
    // 1) mi salvo i nodi espansi
    List<String> liExpanded = null;
    if (radiceCds != null)
      liExpanded = radiceCds //
          .toList() //
          .stream() //
          .filter(cds -> cds.isExpanded()) //
          .map(cds -> cds.getCodice()) //
          .collect(Collectors.toList());
    // 2) creo la radice dei CodStat
    radiceCds = new CodStat();
    radiceCds.setExpanded(true);
    // 3) leggo tutti i CodStat e le statistiche dal DB
    SqlGest sqlg = (SqlGest) sqlgest;
    List<CodStat> li = sqlg.getListCodStat();
    // 4 ) leggo statistiche di movimenti per ogni CodStat
    mapStatCds = sqlg.getMapStatisticaCodStatInMov();
    // 5) carico la radice con i dati dal DB (anche l'ultimo con "99")
    li.forEach(cds -> {
      CodStat mpCds = mapStatCds.getOrDefault(cds.getCodice(), null);
      if (null != mpCds) {
        cds.setQtaMovs(mpCds.getQtaMovs());
        cds.setDare(mpCds.getDare());
        cds.setAvere(mpCds.getAvere());
      } else
        cds.setQtaMovs(0);
      radiceCds.addNodo(cds);
    });
    li.forEach(cds -> radiceCds.addNodo(cds));
    // 6) rimetto i nodi espansi
    if (null != liExpanded) {
      for (String sz : liExpanded) {
        CodStat cds = radiceCds.find(sz);
        if (null != cds)
          cds.setExpanded(true);
      }
    }
    // 7) creo il TreeItem da dare alla vista TreeTableView
    codStatData = costruisciTreeItem(radiceCds);
    return codStatData;
  }

  public TreeItem<CodStat> costruisciTreeItem(CodStat no) {
    TreeItem<CodStat> item = new TreeItem<>(no);
    item.setExpanded(no.isExpanded());
    no.getFigli().forEach(f -> item.getChildren().add(costruisciTreeItem(f)));
    return item;
  }

  public TreeItem<CodStat> findTreeItem(TreeItem<CodStat> trit, String cds) {
    if (null == trit || null == cds)
      return null;
    if (trit.getValue().getCodice().equals(cds))
      return trit;
    for (TreeItem<CodStat> ti : trit.getChildren()) {
      TreeItem<CodStat> ret = findTreeItem(ti, cds);
      if (null != ret)
        return ret;
    }
    return null;
  }

  /*
   * Aggiunge un nuovo CodStat o modifica uno esistente nella radice dei CodStat
   * {@link #radiceCds}
   * @param cdsLavoro
   * @deprecated usare la {@link CodStat#spostaNodo(CodStat, CodStat)}
   */
  //  @Deprecated
  //  public void addModifCodStat(CodStat cdsLavoro) {
  //    if (null == cdsLavoro)
  //      return;
  //    cdsLavoro.setModified(true);
  //    CodStat trov = radiceCds.find(cdsLavoro.getIdCodStat());
  //    if ( null == trov)
  //      trov = radiceCds.find(cdsLavoro.getCodice());
  //    if (null == trov) {
  //      radiceCds.addNodo(cdsLavoro);
  //    } else {
  //      trov.modify(cdsLavoro);
  //    }
  //  }

  public void salvaModifCodStat() {
    List<CodStat> liCds = radiceCds.toList();
    for (CodStat cds : liCds) {
      if (null == cds.getPadre())
        continue;
      if (cds.getIdCodStat() == 0 || cds.isModified() || cds.isDeletedFromDB())
        salvaModifCodStat(cds);
    }
  }

  /**
   * Salva le modifiche fatte al CodStat partendo dalla radice e scandendo tutto
   * l'alber alla ricerca:
   * <ol>
   * <li>Se <code>CodStat.idCodStat == 0</code> allora trattasi di nuovo nodo da
   * inserire nel DB</li>
   * <li>Se <code>CodStat.modified == true </code>allora trattasi di nodo da
   * aggiornare (la descrizione e' cambiata) nel DB</li>
   * <li>Se <code>CodStat.deletedFromDB == true</code> allora trattasi di nodo
   * da cancellare dal DB</li>
   * </ol>
   *
   * @param cdsLavoro
   */
  private void salvaModifCodStat(CodStat cdsLavoro) {
    SqlGest sqlg = (SqlGest) sqlgest;
    if (cdsLavoro.getIdCodStat() == 0) {
      // nuovo nodo da inserire nel DB
      sqlg.insertCodStat(cdsLavoro);
      cdsLavoro.setModified(false);
      cdsLavoro.setExpanded(true);
    } else if (cdsLavoro.isModified()) {
      // nodo esistente da aggiornare nel DB
      sqlg.updadeCodStat(cdsLavoro);
      cdsLavoro.setModified(false);
      cdsLavoro.setExpanded(true);
    } else if (cdsLavoro.isDeletedFromDB()) {
      // nodo esistente da cancellare dal DB
      sqlg.deleteCodStat(cdsLavoro);
      cdsLavoro.setDeletedFromDB(false);
    }
    cdsLavoro.getFigli().forEach(f -> {
      if (f.isModified()) {
        salvaModifCodStat(f);
        f.setModified(false);
      }
    });
  }

  /**
   * Riporta a null tutti i riferimenti ai codstat sui record movimenti, in modo
   * da poterli ricalcolare
   *
   * @param szCodStat
   * @param dareX
   * @param avereX
   */
  public void azzeraRifACodStat() {
    sqlgest.azzeraIdCodStats(null);
    readCodStatData();
  }

  public void azzeraTotaliCodStat() {
    radiceCds.clearTotale();
  }

  public void aggiornaTotaliCodStat(String szCodStat, Double dareX, Double avereX) {
    BigDecimal bdDare = BigDecimal.ZERO;
    BigDecimal bdAvere = BigDecimal.ZERO;
    if (null != dareX)
      bdDare = BigDecimal.valueOf(dareX.doubleValue());
    if (null != avereX)
      bdAvere = BigDecimal.valueOf(avereX.doubleValue());
    aggiornaTotaliCodStat(szCodStat, bdDare, bdAvere);
  }

  public void aggiornaTotaliCodStat(String szCodStat, Number dareX, Number avereX) {
    if (null == dareX || null == avereX)
      return;
    var szCdS = szCodStat == null ? "99" : szCodStat;
    // codStatData.addImporto(szCdS, dareX, avereX);
    CodStat cds = radiceCds.find(CodStat.normalizza(szCdS));
    if (null == cds)
      cds = radiceCds.find("99");
    if (null != cds) {
      cds.addDare(dareX.doubleValue());
      cds.addAvere(avereX.doubleValue());
    } else
      s_log.warn("CodStat {} non trovato per aggiornamento Totali", szCodStat);
  }

  public boolean isPadreCercaCodstat(Scene sc) {
    return padreCercaCodstat != null && padreCercaCodstat.equals(sc);
  }

  public String getCampiFiltro() {
    StringBuilder szRet = new StringBuilder();
    for (ESqlFiltri fl : ESqlFiltri.values()) {
      if (fl.isSet(filtriQueryMovimenti) && fl.getFlag() < ESqlFiltri.AllSets.getFlag())
        szRet.append(String.format(" AND %s = ?", fl.name().toLowerCase()));
    }
    return szRet.toString();
  }

  public boolean scartaVoce(String descr) {
    if (descr == null)
      return true;
    String sz = descr.trim().toLowerCase();
    return scartaVoci.contains(sz);
  }

  public void setSkin(String pSk) {
    if ( !Utils.isChanged(skin, pSk))
      return;
    skin = pSk;
    mainCSS = null;
    props.setProperty(AppProperties.CSZ_PROP_SKIN, skin);
    /* URL url = */ getUrlSkin();
    firePropertyChange(Consts.EVT_CHANGESKIN, null, skin);
  }

  public URL getUrlSkin() {
    if (null != mainCSS)
      return mainCSS;
    if (null == skin)
      skin = Consts.CSZ_MAIN_APP_CSS;
    String skinCss = String.format("%s.css", skin);
    mainCSS = mainApp.getClass().getResource(skinCss);
    if (null == mainCSS)
      mainCSS = mainApp.getClass().getClassLoader().getResource(skinCss);
    return mainCSS;
  }

  @Override
  public void changeSkin() {
    // nothing to do !
  }

  @Override
  public void closeApp(AppProperties p_props) {
    for (PropertyChangeListener pl : propsChange.getPropertyChangeListeners())
      propsChange.removePropertyChangeListener(pl);

    p_props.setIntProperty(Consts.PROP_FLAG_FILTRI, filtriQueryMovimenti);
    p_props.setIntProperty(Consts.PROP_QTA_THREADS, qtaThreads);
    p_props.setIntProperty(Consts.PROP_PERC_INDOV, getPercIndov());
    String sz;
    if (null != scartaVoci) {
      sz = String.join(",", scartaVoci);
      p_props.setProperty(Consts.PROP_PROP_SCARTA, sz);
    }
    if (null != excludeCols) {
      sz = excludeCols.stream().map(s -> s.toString()).collect(Collectors.joining(","));
      p_props.setProperty(Consts.PROP_EXCLUDEDCOLS, sz);
    }

  }

  public Path backupDB() {
    DBConn db = getDbConn();
    Path pth = null;
    String szDirBak = "C:\\BackupDB";
    Path pthBak = Paths.get(szDirBak);
    if ( !Files.exists(pthBak, LinkOption.NOFOLLOW_LINKS)) {
      try {
        Files.createDirectories(pthBak);
      } catch (Exception e) {
        s_log.error("Errore creazione path backup DB: {}", e.getMessage(), e);
        szDirBak = ".";
      }
    }
    if (db != null) {
      pth = db.backupDB(pthBak);
      if (pth != null)
        s_log.info("Backup del DB in {}", pth.toString());
    }
    return pth;
  }

  @Override
  public void forceClose() {
    // nothing to do, but this method is required by the IStartApp interface
  }
}
