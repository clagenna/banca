package sm.clagenna.banca.javafx;

import java.awt.Desktop;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javafx.application.Platform;
import javafx.beans.value.ObservableValue;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TableView.TableViewSelectionModel;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Modality;
import javafx.stage.Stage;
import lombok.Getter;
import lombok.Setter;
import sm.clagenna.banca.dati.Consts;
import sm.clagenna.banca.dati.DataModel;
import sm.clagenna.banca.dati.RigaBanca;
import sm.clagenna.banca.dati.cds.CodStat;
import sm.clagenna.banca.dati.csv.CsvFileContainer;
import sm.clagenna.banca.dati.csv.CsvImpFile;
import sm.clagenna.banca.sql.ConstsSQL;
import sm.clagenna.banca.sql.ISQLGest;
import sm.clagenna.banca.sql.SqlGestFactory;
import sm.clagenna.stdcla.javafx.AutoCompleteComboBoxListener;
import sm.clagenna.stdcla.javafx.IStartApp;
import sm.clagenna.stdcla.javafx.JFXUtils;
import sm.clagenna.stdcla.javafx.MessageDialog;
import sm.clagenna.stdcla.javafx.TableViewFiller;
import sm.clagenna.stdcla.sql.DBConn;
import sm.clagenna.stdcla.sql.Dataset;
import sm.clagenna.stdcla.utils.AppProperties;
import sm.clagenna.stdcla.utils.ParseData;
import sm.clagenna.stdcla.utils.Utils;
import sm.clagenna.stdcla.utils.sys.ex.DatasetException;

public class ResultView implements Initializable, IStartApp, PropertyChangeListener {
  private static final Logger s_log = LogManager.getLogger(ResultView.class);

  public static final String CSZ_FXMLNAME = "ResultView.fxml";

  @FXML
  protected ComboBox<String>  cbTipoBanca;
  @FXML
  protected ComboBox<String>  cbQuery;
  @FXML
  protected ComboBox<Integer> cbAnnoComp;
  @FXML
  protected ComboBox<String>  cbMeseComp;
  @FXML
  protected TextField         txParola;
  @FXML
  protected TextArea          txWhere;
  @FXML
  private Button              btCerca;
  @FXML
  protected ComboBox<String>  cbSaveQuery;
  @FXML
  private Button              btSaveQuery;
  @FXML
  private Button              btExportCsv;
  @FXML
  private Button              btMostraCodStat;
  @FXML
  private Button              btAssignCodStat;
  @FXML
  private Label               lbAssignCodStat;
  @FXML
  private Button              btIndovinaCodStat;
  @FXML
  protected CheckBox          ckRegExp;
  @FXML
  private CheckBox            ckScartaImp;
  @FXML
  private CheckBox            ckLanciaExcel;
  @FXML
  private CheckBox            ckCvsBlankOnZero;

  @FXML
  private TableView<List<Object>> tblview;
  @FXML
  private Label                   lbMsg;

  @Getter @Setter
  private Scene myScene;
  private Stage lstage;
  //   private AppProperties       m_prQries;
  private LoadBancaMainApp       m_appmain;
  @Getter
  private AppProperties          mainProps;
  private ISQLGest               m_db;
  private Map<String, String>    m_mapQry;
  private Integer                m_fltrAnnoComp;
  private String                 m_fltrMeseComp;
  private String                 m_fltrWhere;
  private String                 m_fltrParola;
  private String                 m_fltrTipoBanca;
  @Getter @Setter
  private boolean                fltrParolaRegEx;
  private String                 m_qry;
  @Getter @Setter
  private GestResViewQueryParams m_gestQry;
  private TableViewFillerBanca   m_tbvf;
  private Path                   m_CSVfile;
  private DataModel              model;
  @Getter @Setter
  private boolean                csvBlankOnZero;
  private CodStat                m_codStatSel;
  private boolean                bSemaf;
  private boolean                bSemafCercaClick;
  private Double                 precDare;
  private Double                 precAvere;

  @SuppressWarnings("unused")
  private AutoCompleteComboBoxListener<String> autoCbComp;

  private DBConn dbconn;

  private boolean bBackGrRunning;

  private List<List<Object>> liSelRowsForCodStat;

  public ResultView() {
    //
  }

  @Override
  public void initialize(URL p_location, ResourceBundle p_resources) {
    // initApp(null);
  }

  @Override
  public void initApp(AppProperties p_props) {
    TableViewFiller.setNullRetValue("");
    m_appmain = LoadBancaMainApp.getInst();
    m_appmain.addResView(this);
    mainProps = m_appmain.getProps();
    model = DataModel.getInst();
    dbconn = model.getDbConn();
    model.addPropertyChangeListener(this);

    scegliDB();
    caricaComboTipoBanca();
    caricaComboAnno();
    caricaComboMesecomp();
    // caricaComboQueries();
    caricaComboQueriesFromDB();
    txParola.textProperty().addListener((obj, old, nv) -> txParolaSel(obj, old, nv));
    txWhere.textProperty().addListener((obj, old, nv) -> txWhereSel(obj, old, nv));
    caricaComboQrySalvate();
    impostaForma(mainProps);
    if (lstage != null)
      lstage.setOnCloseRequest(_ -> {
        closeApp(mainProps);
      });

    Image img = new Image("sm/clagenna/banca/javafx/magic-hat.png");
    ImageView view = new ImageView(img);
    view.setFitHeight(40);
    view.setPreserveRatio(true);
    btIndovinaCodStat.setGraphic(view);
    // non ho ancora l'elenco delle colonne della tableview, quindi non posso ripristinare le dimensioni delle colonne
    //    Platform.runLater(() -> {
    //      JFXUtils.restoreTableviewColWidth(tblview, mainProps, Consts.PROP_COLRESVIEW);
    //    });
    abilitaBottoni();
  }

  private void scegliDB() {
    m_db = SqlGestFactory.get(dbconn.getServerId());
    m_db.setDbconn(dbconn);
  }

  private void caricaComboQrySalvate() {
    m_gestQry = new GestResViewQueryParams(this);
    m_gestQry.caricaCombo(cbSaveQuery);
    btSaveQuery.setDisable(true);
    autoCbComp = new AutoCompleteComboBoxListener<String>(cbSaveQuery);
    cbSaveQuery //
        .getEditor() //
        .textProperty() //
        .addListener( //
            (obj, old, nv) -> cbSaveQueryUpd(obj, old, nv) //
        );
  }

  private void caricaComboTipoBanca() {
    List<String> li = m_db.getListTipoCard();
    cbTipoBanca.getItems().clear();
    cbTipoBanca.getItems().add((String) null);
    cbTipoBanca.getItems().addAll(li);
  }

  private void caricaComboAnno() {
    List<Integer> li = m_db.getListAnni();
    cbAnnoComp.getItems().clear();
    cbAnnoComp.getItems().add((Integer) null);
    cbAnnoComp.getItems().addAll(li);
  }

  private void caricaComboMesecomp() {
    if ( !Utils.isValue(m_fltrAnnoComp)) {
      cbMeseComp.getItems().clear();
      return;
    }
    List<String> li = m_db.getListMeseComp(m_fltrAnnoComp);
    cbMeseComp.getItems().clear();
    cbMeseComp.getItems().add((String) null);
    cbMeseComp.getItems().addAll(li);
  }

  @SuppressWarnings("unused")
  private void caricaComboQueries() {
    m_mapQry = new HashMap<>();
    List<String> liQry = new ArrayList<>();
    Set<Object> keys = mainProps.getProperties().keySet();
    for (Object k : keys) {
      String szKey = k.toString();
      if ( !szKey.startsWith("QRY."))
        continue;
      String szDiz = szKey.substring(4).replace('.', ' ');
      m_mapQry.put(szDiz, szKey);
      liQry.add(szDiz);
    }
    cbQuery.getItems().clear();
    cbQuery.getItems().add((String) null);
    cbQuery.getItems().addAll(liQry);
    if (null != liQry && liQry.size() == 1) {
      cbQuery.getSelectionModel().select(1);
      cbQuerySel(null);
    }

  }

  private void caricaComboQueriesFromDB() {
    m_mapQry = m_db.getListDBViews();
    List<String> liNam = new ArrayList<String>(m_mapQry.keySet());
    Collections.sort(liNam);
    cbQuery.getItems().clear();
    cbQuery.getItems().add((String) null);
    cbQuery.getItems().addAll(liNam);
    if (null != liNam && liNam.size() == 1)
      cbQuery.getSelectionModel().select(1);
    String szLastQry = mainProps.getProperty(Consts.PROP_RESVIEWQRY);
    if (Utils.isValue(szLastQry)) {
      int k = liNam.indexOf(szLastQry);
      if (k > 0)
        cbQuery.getSelectionModel().select(k + 1);
    }
    cbQuerySel(null);
  }

  private void impostaForma(AppProperties p_props) {
    lstage = null;
    if (myScene == null)
      myScene = btCerca.getScene();
    if (lstage == null && myScene != null)
      lstage = (Stage) myScene.getWindow();
    if (lstage == null) {
      s_log.error("Non trovo lo stage per ResultView");
      return;
    }
    JFXUtils.readPosStage(lstage, p_props, Consts.PROP_POSRESVIEW);
    myScene.addEventFilter(KeyEvent.KEY_PRESSED, ev -> gestKey(ev));
    changeSkin();
  }

  private void caricaCercaCodStat() {
    try {
      FXMLLoader fxmll = new FXMLLoader(getClass().getResource(CercaCodStat.CSZ_FXMLNAME));
      Parent radice = fxmll.load();
      Scene scene = new Scene(radice);
      Stage stage = new Stage();
      stage.setScene(scene);
      stage.initModality(Modality.NONE);
      stage.initOwner(lstage);
      stage.show();
      CercaCodStat figlio = fxmll.getController();
      model.setPadreCercaCodstat(myScene);
      figlio.initApp(mainProps);
    } catch (Exception e) {
      s_log.error("Errore caricamento CercaCodStat, msg = {}", e.getMessage(), e);
    }
  }

  private Object gestKey(KeyEvent ev) {
    // System.out.printf("ResultView.gestKey(%s)\n", ev.toString());

    switch (ev.getCode()) {
      case F5:
        ev.consume();
        btCercaClick(null);
        break;
      case S:
        if (ev.isControlDown()) {
          ev.consume();
          btSaveQueryClick(null);
        }
        break;
      case ENTER:
        ev.consume();
        btCercaClick(null);
        break;
      case QUOTE:
        if (ev.isShiftDown()) {
          ev.consume();
          // caricaCercaCodStat();
          // LoadBancaMainApp.getInst().showHelpPopup(lstage, shortcuts);
          String szPrologo = "Hai premuto 'Quote' + Shift per mostrare la guida agli shortcuts";
          JFXUtils.showHelpPopup(lstage, szPrologo, Consts.main_shortcuts, "Guida agli shortcuts");
        }
        break;
      default:
        break;

    }
    return null;
  }

  private Object tblRigaKeyPressed(KeyEvent p_e) {
    // System.out.printf("ProvaGuess.tblRigaKeyPressed(%s)\n", e.toString());
    switch (p_e.getCode()) {
      case KeyCode.ADD:
      case KeyCode.PLUS:
        p_e.consume();
        caricaCercaCodStat();
        break;
      case KeyCode.DELETE:
        p_e.consume();
        ObservableList<List<Object>> righe = tblview.getSelectionModel().getSelectedItems();
        tableRow_deleteMov(righe);
        break;
      case QUOTE:
        if (p_e.isShiftDown()) {
          p_e.consume();
          // caricaCercaCodStat();
          // LoadBancaMainApp.getInst().showHelpPopup(lstage, shortcuts);
          String szPrologo = "Hai premuto 'Quote' + Shift per mostrare la guida agli shortcuts";
          JFXUtils.showHelpPopup(lstage, szPrologo, Consts.main_shortcuts, "Guida agli shortcuts");
        }
        break;
      default:
        break;
    }
    return null;
  }

  @Override
  public void changeSkin() {
    URL url = model.getMainCSS();
    if (null == url || null == myScene)
      return;
    myScene.getStylesheets().clear();
    myScene.getStylesheets().add(url.toExternalForm());
  }

  @Override
  public void closeApp(AppProperties p_props) {
    m_appmain.removeResView(this);
    JFXUtils.saveTableviewColWidth(tblview, p_props, Consts.PROP_COLRESVIEW);
    autoCbComp = null;
    String szLastQry = cbQuery.getSelectionModel().getSelectedItem();
    if (Utils.isValue(szLastQry))
      p_props.setProperty(Consts.PROP_RESVIEWQRY, szLastQry);
    if (null != m_gestQry)
      m_gestQry.closeApp(p_props);
    if (myScene == null) {
      s_log.error("Il campo Scene risulta = **null**");
      return;
    }
    model.removePropertyChangeListener(this);
    JFXUtils.savePosStage(lstage, p_props, Consts.PROP_POSRESVIEW);
  }

  @FXML
  void cbTipoBancaSel(ActionEvent event) {
    m_fltrTipoBanca = cbTipoBanca.getSelectionModel().getSelectedItem();
    s_log.debug("ResultView.cbTipoBancaSel(\"{}\"):", m_fltrTipoBanca);
    abilitaBottoni();
  }

  @FXML
  void cbAnnoCompSel(ActionEvent event) {
    Integer ii = cbAnnoComp.getSelectionModel().getSelectedItem();
    if (ii == null) {
      m_fltrAnnoComp = null;
      model.setAnnoComp(0);
      caricaComboMesecomp();
      abilitaBottoni();
      return;
    }
    m_fltrAnnoComp = ii;
    model.setAnnoComp(m_fltrAnnoComp);
    s_log.debug("ResultView.cbAnnoCompSel({}):", m_fltrAnnoComp);
    caricaComboMesecomp();
    abilitaBottoni();
  }

  @FXML
  void cbMeseCompSel(ActionEvent event) {
    if (bSemaf)
      return;
    m_fltrMeseComp = cbMeseComp.getSelectionModel().getSelectedItem();
    s_log.debug("ResultView.cbMeseCompSel(\"{}\"):", m_fltrMeseComp);
    abilitaBottoni();
  }

  @FXML
  void cbQuerySel(ActionEvent event) {
    String szK = cbQuery.getSelectionModel().getSelectedItem();
    if (null == szK)
      m_qry = null;
    else
      m_qry = m_mapQry.get(szK);
    model.setComboQuery(m_qry); // ??
    s_log.debug("ResultView.cbQuerySel():" + szK);
    abilitaBottoni();
  }

  @FXML
  void txWhereSel(ObservableValue<? extends String> obj, String old, String nval) {
    if (bSemaf)
      return;
    m_fltrWhere = nval;
    // s_log.debug("ResultView.txWhereSel({}):", m_fltrWhere);
    abilitaBottoni();
  }

  @FXML
  void txParolaSel(ObservableValue<? extends String> obj, String old, String nval) {
    // System.out.printf("ResultView.txParolaSel(%s)\n", nval);
    m_fltrParola = nval;
    // s_log.debug("ResultView.txWhereSel({}):", m_fltrWhere);
    abilitaBottoni();
  }

  /**
   * Abilita il bottone di salvataggio della query solo se il nome della query
   * e' valido
   * 
   * @param obj
   * @param old
   * @param nv
   * @return null
   */
  private Object cbSaveQueryUpd(ObservableValue<? extends String> obj, String old, String nv) {
    btSaveQuery.setDisable( ! (Utils.isValue(nv) && nv.length() > 2));
    return null;
  }

  private void abilitaBottoni() {
    boolean bv = Utils.isValue(m_qry);
    bSemaf = false;
    btCerca.setDisable( !bv);
    btExportCsv.setDisable( !bv);
    btAssignCodStat.setDisable( !Utils.isValue(m_codStatSel));
    if (bv) {
      ObservableList<List<Object>> li = tblview.getItems();
      bv = li != null && li.size() > 2;
      btExportCsv.setDisable( !bv);
    }
  }

  @FXML
  private void btCercaClick(ActionEvent event) {
    // System.out.printf("ResultView.btCercaClick(semaf=%s)\n", Boolean.toString(bSemafCercaClick));
    // System.out.println(StackViewer.viewStackTrace("btCercaClick()"));
    if (bSemafCercaClick)
      return;
    // chiamando btCercaClick() dal propertyChange( EVT_FILTER_CODSTAT )(piu sotto)
    // ricevo 2 chiamate consecutive !?! Per cui bSema viene spento solo alla fine del thread
    // creaTableResultThread(szQryFltr);
    //    System.out.printf("ResultView.btCercaClick(semaf=%s)\n", Boolean.toString(bSemafCercaClick));
    //    printStackTrace();
    bSemafCercaClick = true;
    try {
      if (null != event) {
        if (event.getSource() instanceof String szCodstat) {
          m_fltrWhere = String.format("codstat like '%s%%'", szCodstat);
          txWhere.setText(m_fltrWhere);
        }
      }
    } finally {
      // bSemafCercaClick = false;
    }
    try {
      String szQryFltr = creaQuery();
      // test validita query
      DBConn dbc = m_db.getDbconn();
      if ( !dbc.testQuery(szQryFltr))
        return;
      creaTableResultThread(szQryFltr);
      abilitaBottoni();
    } catch (Exception e) {
      e.printStackTrace();
    } finally {
      bSemafCercaClick = false;
      // System.out.println("FINE ResultView.btCercaClick()\n");
    }
  }

  @SuppressWarnings("unused")
  private void printStackTrace() {
    StackTraceElement[] ll = Thread.currentThread().getStackTrace();
    int k = 0;
    final int MAX = 50;
    for (StackTraceElement stk : ll) {
      String sz = stk.toString();
      if (sz.contains("getStackTrace") || sz.contains("printStackTrace"))
        continue;
      System.out.println("\t" + sz);
      if (k++ > MAX)
        break;

    }
  }

  @FXML
  void btSaveQueryClick(ActionEvent event) {
    String szNam = cbSaveQuery.getSelectionModel().getSelectedItem();
    if ( !m_gestQry.saveQuery(szNam))
      MessageDialog.messageDialog(AlertType.ERROR, m_gestQry.getErrorMesg());
    else
      m_gestQry.caricaCombo(cbSaveQuery);
  }

  @FXML
  void cbSaveQuerySel(ActionEvent event) {
    // System.out.printf("ResultView.cbSaveQuerySel(%s)\n", cbSaveQuery.getSelectionModel().getSelectedItem());
    if (bSemaf)
      return;
    try {
      bSemaf = true;
      m_gestQry.readQuery(cbSaveQuery.getSelectionModel().getSelectedItem());
    } finally {
      bSemaf = false;
    }
  }

  @FXML
  void ckRegExpClick(ActionEvent event) {
    setFltrParolaRegEx(ckRegExp.isSelected());
  }

  @FXML
  void btMostraCodStatClick(ActionEvent event) {
    // System.out.println("ResultView.btMostraCodStatClick()");
    LoadBancaController cntr = (LoadBancaController) m_appmain.getController();
    cntr.mnuConfMostraCodStatClick(event);
  }

  @FXML
  void btAssignCodStatClick(ActionEvent event) {
    // s_log.debug("ResultView.btAssignCodStatClick() - codStatSel={}", m_codStatSel);
    // System.out.println(StackViewer.viewStackTrace("btAssignCodStatClick()"));
    if ( !Utils.isValue(m_codStatSel))
      return;
    ObservableList<List<Object>> locLi = tblview.getSelectionModel().getSelectedItems();
    if (null == locLi || locLi.size() == 0) {
      String szMsg = String.format("Nessun record di ResView selezionato per l'assegnamento di %s", m_codStatSel);
      s_log.debug(szMsg);
      // MessageDialog.messageDialog(AlertType.WARNING, szMsg);
      liSelRowsForCodStat = null;
      return;
    }
    // faccio una copia dei table row selezionati sulla ResView
    liSelRowsForCodStat = new ArrayList<List<Object>>();
    for (List<Object> el : locLi) {
      List<Object> tmp = new ArrayList<Object>();
      tmp.addAll(el);
      liSelRowsForCodStat.add(tmp);
    }
    Platform.runLater(() -> {
      lstage.getScene().setCursor(Cursor.WAIT);
      btAssignCodStat.setDisable(true);
    });
    // System.out.printf("ResultView.btAssignCodStatClick(sel=%d)\n", li.size());
    try {
      m_db.beginTrans();
      for (List<Object> elem : liSelRowsForCodStat) {
        RigaBanca riga = RigaBanca.parse(elem);
        riga.setCodstat(m_codStatSel.getCodice());
        m_db.updateCodStat(riga);
        elem.set(EColsTableView.codstat.getColNo(), m_codStatSel);
        model.aggiornaTotaliCodStat2(m_codStatSel.getCodice(), riga.getDare(), riga.getAvere());
      }
    } finally {
      m_db.commitTrans();
    }
    s_log.info("Aggegnato cod. stat. {} a {} records", m_codStatSel, liSelRowsForCodStat.size());
    Platform.runLater(() -> {
      model.firePropertyChange(Consts.EVT_TREECODSTAT_CHANGED, null, m_codStatSel);
      btAssignCodStat.setDisable(false);
      lstage.getScene().setCursor(Cursor.DEFAULT);
      btCercaClick(null);
    });

    // s_log.debug("END -- btAssignCodStatClick() (lanciato btCercaClick() alla fine)");
  }

  @FXML
  void btIndovinaCodStatClick(ActionEvent event) {
    LoadBancaController cntr = (LoadBancaController) m_appmain.getController();
    cntr.mnuConfMostraGuessCodStatClick(null);
  }

  private String creaQuery() {
    String szQryFltr = null;
    if (m_qry == null) {
      s_log.warn("Non hai selezionato una query");
      return szQryFltr;
    }
    int n = m_qry.indexOf(ConstsSQL.QRY_TRUE);
    if (n < 0) {
      s_log.warn("Query \"{}\" malformata", m_qry);
      return szQryFltr;
    }
    String szLeft = m_qry.substring(0, n + ConstsSQL.QRY_TRUE.length());
    String szRight = m_qry.substring(n + ConstsSQL.QRY_TRUE.length());
    StringBuilder szFiltr = new StringBuilder();
    if (Utils.isValue(m_fltrTipoBanca)) {
      szFiltr.append(String.format(" AND tipo='%s'", m_fltrTipoBanca));
    }
    if (Utils.isValue(m_fltrAnnoComp)) {
      szFiltr.append(String.format(" AND movStr like '%d%%'", m_fltrAnnoComp));
    }
    if (Utils.isValue(m_fltrMeseComp)) {
      szFiltr.append(String.format(" AND movStr='%s'", m_fltrMeseComp));
    }

    if (Utils.isValue(m_fltrParola) && m_fltrParola.trim().length() >= 1) {
      if ( !fltrParolaRegEx)
        szFiltr.append(String.format(" AND descr LIKE '%%%s%%'", m_fltrParola));
    }
    if (Utils.isValue(m_fltrWhere) && m_fltrWhere.length() > 3) {
      szFiltr.append(String.format(" AND %s", m_fltrWhere));
    }
    szQryFltr = String.format("%s %s %s", szLeft, szFiltr.toString(), szRight);
    return szQryFltr;
  }

  private void creaTableResultThread(String szQryFltr) {
    // System.out.println("ResultView.creaTableResultThread()");
    // System.out.println(StackViewer.viewStackTrace("ResultView.creaTableResultThread()"));
    TableViewFiller.setNullRetValue("");

    m_tbvf = new TableViewFillerBanca(tblview, dbconn);
    m_tbvf.setProps(mainProps);
    m_tbvf.setPropPrefix(Consts.PROP_COLRESVIEW);

    // m_tbvf.setResView(this);
    if (fltrParolaRegEx) {
      m_tbvf.setFltrParolaRegEx(fltrParolaRegEx);
      m_tbvf.setFltrParola(m_fltrParola);
    }
    m_tbvf.setSzQry(szQryFltr);
    m_tbvf.setScartaImpTrasf(ckScartaImp.isSelected());

    ExecutorService backGrService = Executors.newFixedThreadPool(1);
    Platform.runLater(() -> {
      lstage.getScene().setCursor(Cursor.WAIT);
      btCerca.setDisable(true);
    });

    try {
      m_tbvf.setOnRunning(_ -> {
        s_log.debug("TableViewFiller task running...");
        // System.out.println(StackViewer.viewStackTrace("Res View"));
      });
      m_tbvf.setOnSucceeded(_ -> {
        s_log.debug("TableViewFiller task Finished!");
        Platform.runLater(() -> {
          abilitaButtEselRows();
        });
      });
      m_tbvf.setOnFailed(_ -> {
        s_log.debug("TableViewFiller task failure");
        Platform.runLater(() -> {
          abilitaButtEselRows();
        });
      });
      if ( !bBackGrRunning) {
        backGrService.execute(m_tbvf);
        bBackGrRunning = true;
      }
    } catch (Exception e) {
      s_log.error("Errore task TableViewFiller");
    } finally {
      bBackGrRunning = false;
    }
    bSemaf = false;
    backGrService.shutdown();

    // Context menu open document
    MenuItem mi1 = new MenuItem("Vedi Documento");
    mi1.setOnAction((ActionEvent _) -> {
      tableRow_dblclick(null);
    });
    MenuItem mi2 = new MenuItem("Cancella Movimento");
    mi2.setOnAction((ActionEvent _) -> {
      // List<Object> rows = tblview.getSelectionModel().getSelectedItem();
      ObservableList<List<Object>> righe = tblview.getSelectionModel().getSelectedItems();
      tableRow_deleteMov(righe);
    });
    MenuItem mi3 = new MenuItem("Copia Riga");
    mi3.setOnAction((ActionEvent _) -> {
      copiaRiga_click(null);
    });
    ContextMenu menu = new ContextMenu();
    menu.getItems().addAll(mi1, mi2, mi3);
    // liBanca.setContextMenu(menu);
    tblview.setContextMenu(menu);

    tblview.setRowFactory(_ -> new TableRow<List<Object>>() {
      {
        setOnMouseClicked(ev -> {
          if (isEmpty())
            return;
          if (ev.getClickCount() == 2) {
            tableRow_dblclick(this);
          }
        });
      }
    });
    tblview.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
    tblview.setOnKeyPressed(e -> tblRigaKeyPressed(e));
  }

  private void abilitaButtEselRows() {
    lstage.getScene().setCursor(Cursor.DEFAULT);
    btCerca.setDisable(false);
    btExportCsv.setDisable(false);
    bSemaf = false;
    bBackGrRunning = false;
    JFXUtils.restoreTableviewColWidth(tblview, mainProps, Consts.PROP_COLRESVIEW);

    if (null == liSelRowsForCodStat || liSelRowsForCodStat.size() == 0) {
      liSelRowsForCodStat = null;
      return;
    }
    TableViewSelectionModel<List<Object>> selmod = tblview.getSelectionModel();
    liSelRowsForCodStat.forEach(c -> vediESelezionaLaRigaGiusta(selmod, c));
  }

  private Object vediESelezionaLaRigaGiusta(TableViewSelectionModel<List<Object>> selmod, List<Object> c) {
    int k = 0;
    for (List<Object> aa : tblview.getItems()) {
      k++;
      int coln = EColsTableView.tipo.getColNo();
      String tabTipo = (String) aa.get(coln);
      String mioTipo = (String) c.get(coln);
      if ( !Utils.isValueEq(tabTipo, mioTipo))
        continue;

      coln = EColsTableView.dtmov.getColNo();
      String tabDtMov = (String) aa.get(coln);
      String mioDtMov = (String) c.get(coln);
      if ( !Utils.isValueEq(tabDtMov, mioDtMov))
        continue;
      // passando a SQLite qui mi torna un Float invece che un Double ?!?
      coln = EColsTableView.dare.getColNo();
      var vvDare = aa.get(coln);
      Double tabDare = vvDare instanceof Float ? ((Float) vvDare).doubleValue() : (Double) vvDare;
      vvDare = c.get(coln);
      Double mioDare = vvDare instanceof Float ? ((Float) vvDare).doubleValue() : (Double) vvDare;
      if ( !Utils.isValueEq(tabDare, mioDare))
        continue;

      coln = EColsTableView.avere.getColNo();
      var vvAvere = aa.get(coln);
      Double tabAvere = vvAvere instanceof Float ? ((Float) vvAvere).doubleValue() : (Double) vvAvere;
      vvAvere = c.get(coln);
      Double mioAvere = vvAvere instanceof Float ? ((Float) vvAvere).doubleValue() : (Double) vvAvere;
      if ( !Utils.isValueEq(tabAvere, mioAvere))
        continue;

      coln = EColsTableView.descr.getColNo();
      String tabDescr = (String) aa.get(coln);
      String mioDescr = (String) c.get(coln);
      if ( !Utils.isValueEq(tabDescr, mioDescr))
        continue;
      selmod.select(k - 1);
      break;
    }
    return null;
  }

  @Override
  public void propertyChange(PropertyChangeEvent evt) {
    // System.out.printf("ResultView.propertyChange(\"%s=%s\")\n", evt.getPropertyName(), evt.getNewValue().toString());
    String szEvt = evt.getPropertyName();
    switch (szEvt) {

      case Consts.EVT_CHANGESKIN:
        changeSkin();
        break;

      case Consts.EVT_SELCODSTAT:
        m_codStatSel = (CodStat) evt.getNewValue();
        if (null == m_codStatSel)
          break;
        Platform.runLater(() -> {
          // questa e' un po troppo immediata e nel assegnare il codstat alla riga selezionata della ResView
          // potrei aver semplicemente selezionato il padre di un codstat e quindi non avere ancora selezionato la riga giusta della ResView
          // btAssignCodStatClick(null);
          // lasciamo che l'utente prema il bottone per assegnare il codstat alla riga selezionata della ResView
          String szLb = "...";
          if (null != m_codStatSel)
            szLb = m_codStatSel.getDescr();
          btAssignCodStat.setText(m_codStatSel.getCodice());
          lbAssignCodStat.setText(szLb);
          abilitaBottoni();
        });
        break;

      case Consts.EVT_FILTER_CODSTAT:
        if (evt.getNewValue() instanceof CodStat cds) {
          String szFltrCodstat = cds.getCodice();
          ActionEvent nevt = new ActionEvent(szFltrCodstat, null);
          Platform.runLater(() -> btCercaClick(nevt));
        }
        break;

      case Consts.EVT_DATASET_CREATED:
        if (evt.getNewValue() instanceof Integer nv) {
          var fmt = NumberFormat.getInstance(Locale.getDefault());
          String szMsg = String.format("Letti %s recs", fmt.format(nv));
          Platform.runLater(() -> lbMsg.setText(szMsg));
        }
        break;

      case Consts.EVT_TREECODSTAT_SELECTED:
        if (evt.getNewValue() instanceof CodStat cds) {
          m_codStatSel = cds;
          String szLb = "...";
          if (null != cds)
            szLb = cds.getDescr();
          btAssignCodStat.setText(m_codStatSel.getCodice());
          lbAssignCodStat.setText(szLb);
          abilitaBottoni();
        }
        break;
        
      case Consts.EVT_CERCACODSTAT:
        // FIXATO dare seguito all'evento solo se *NON* e' aperta la GuessCodStatView
        //        if (myScene.focusOwnerProperty().get() instanceof TableView<?> tbl) {
        //          if (tbl == tblview) {
        //            System.out.println("ResultView. EVT_CERCACODSTAT - Focus sulla TableView");
        //            break;
        //          }
        //        }
        // if ( !LoadBancaMainApp.getInst().isGuessCodStatViewOpened()) {
        if (model.isPadreCercaCodstat(myScene)) {
          if (evt.getNewValue() instanceof CodStat cds) {
            m_codStatSel = cds;
            String szLb = "...";
            if (null != cds)
              szLb = cds.getDescr();
            btAssignCodStat.setText(m_codStatSel.getCodice());
            lbAssignCodStat.setText(szLb);
            abilitaBottoni();
            // idem come sopra
            // questa e' un po troppo immediata e nel assegnare il codstat alla riga selezionata della ResView
            // potrei aver semplicemente selezionato il padre di un codstat e quindi non avere ancora selezionato la riga giusta della ResView
            // btAssignCodStatClick(null);
            // lasciamo che l'utente prema il bottone per assegnare il codstat alla riga selezionata della ResView
          }
        }

        break;

      case Consts.EVT_APP_CLOSE:
        closeApp(mainProps);
        break;

      case Consts.EVT_CLOSE_WIN:
        forceClose();
        break;

    }
  }

  protected void tableRow_dblclick(TableRow<List<Object>> row) {
    //    System.out.println("ResultView.tableRow_dblclick(row):" + (null != row ? row.getClass().getSimpleName() : "**null**"));
    List<Object> r = tblview.getSelectionModel().getSelectedItem();
    Dataset dts = m_tbvf.getDataset();
    int nCol = dts.getColumNo(EColsTableView.idfile.toString());
    if (nCol < 0 || r.size() <= nCol) {
      s_log.warn("Non trovo la colonna {} sulla Table", EColsTableView.idfile.toString());
      return;
    }
    Integer iidFil = (Integer) r.get(nCol);
    if (null == iidFil) {
      s_log.warn("IdFile = {} sulla Table", EColsTableView.idfile.toString());
      return;
    }
    Path lastd = model.getLastDir();
    CsvFileContainer csvf = model.getContCsv();
    CsvImpFile impf = csvf.getFromIndex(iidFil);
    if (null == impf) {
      s_log.warn("IdFile = {} non memorizzato ?", iidFil);
      return;
    }
    Path fullp = impf.fullPath(lastd);
    try {
      if (Desktop.isDesktopSupported()) {
        s_log.info("Apro il documento  {}", fullp.toString());
        Desktop.getDesktop().open(fullp.toFile());
      } else {
        s_log.error("Desktop not supported");
      }
    } catch (IOException e) {
      s_log.error("Desktop launch error:{}", e.getMessage(), e);
    }
  }

  protected void tableRow_deleteMov(ObservableList<List<Object>> rows) {
    //    qui arriva un array di valori
    //    occorre ricostruire la RigaBanca con questi valori identificando
    //    tblview.getColumns().get(0).getText() come nome di colonna
    if (null == rows || rows.size() == 0) {
      s_log.warn("Nessun record selezionato per la cancellazione");
      return;
    }
    // ObservableList<TableColumn<List<Object>, ?>> cols = tblview.getColumns();
    //    cols.forEach(c -> {
    //      RigaBanca rb = RigaBanca.parse(cols, rows);
    //      String szCol = c.getText();
    //      int nCol = EColsTableView.valueOf(szCol).getColNo();
    //      Object val = rows.get(nCol);
    //      s_log.debug("ResultView.tableRow_deleteMov() col={} val={}", szCol, val);
    //    });
    List<RigaBanca> liRiga = new ArrayList<>();
    StringBuilder sb = new StringBuilder();
    sb.append(String.format("Sei sicuro di voler cancellare %d Movimenti selezionati?<br/>", rows.size()));
    for (List<Object> row : rows) {
      RigaBanca rb = RigaBanca.parse(row);
      liRiga.add(rb);
      sb.append(String.format("<br/>%s %s (dare=%s,avere=%s) %s", // tipo, dtmov, dare, avere, descr
          rb.getTiporec(), //
          ParseData.formatDate(rb.getDtmov()), //
          Utils.formatDouble(rb.getDare()), //
          Utils.formatDouble(rb.getAvere()), //
          rb.getDescr()));
    }
    String szLog = sb.toString().replace("<br/>", "\n");
    s_log.info(szLog);
    Optional<ButtonType> btRet = MessageDialog.messageDialog(AlertType.WARNING, sb.toString(), ButtonType.YES);
    if ( !btRet.isPresent() || btRet.get() != ButtonType.YES) {
      s_log.info("Cancellazione Movimenti selezionati annullata dall'utente");
      return;
    }

    liRiga.forEach(rb -> m_db.deleteMovimento(rb));
    s_log.info("Cancellati {} Movimenti selezionati", liRiga.size());
    btCercaClick(null);
  }

  private void copiaRiga_click(ActionEvent event) {
    List<Object> r = tblview.getSelectionModel().getSelectedItem();
    if (null == r || r.size() == 0) {
      s_log.warn("Nessuna riga selezionata per la copia");
      return;
    }
    StringBuilder sb = new StringBuilder();
    Dataset dts = m_tbvf.getDataset();

    try {
      for (int k = 0; k < dts.getQtaCols(); k++) {
        String szCol = dts.getColName(k);
        Object val = r.get(k);
        sb.append(String.format("%s=%s\n", szCol, val));
      }
    } catch (DatasetException e) {
      s_log.error("Errore copia riga selezionata, err={}", e.getMessage(), e);
    }
    String szCopia = sb.toString();
    Utils.copyToClipboard(szCopia);
    MessageDialog.messageDialog(AlertType.INFORMATION, "Copia della riga selezionata sulla clipboard:\n" + szCopia);
    s_log.info("Copia della riga selezionata sulla clipboard:\n{}", szCopia);
  }

  @FXML
  void btExportCsvClick(ActionEvent event) {
    if (m_qry == null) {
      s_log.warn("Non hai selezionato una query");
      return;
    }
    StringBuilder szFilNam = new StringBuilder().append(cbQuery.getSelectionModel().getSelectedItem());
    if (m_fltrTipoBanca != null) {
      szFilNam.append("_").append(m_fltrTipoBanca);
    }
    if (m_fltrAnnoComp != null) {
      szFilNam.append("_").append(m_fltrAnnoComp);
    }
    @SuppressWarnings("unused") LoadBancaController cntrl = (LoadBancaController) LoadBancaMainApp.getInst().getController();
    szFilNam.append("_").append(ParseData.s_fmtDtDate.format(new Date()).replace(' ', '_').replace(':', '-'));
    szFilNam.append(".csv");
    // System.out.println("ResultView.btExportCsvClick():" + szFilNam.toString());
    m_CSVfile = Paths.get(szFilNam.toString());
    try {
      Dataset dts = m_tbvf.getDataset();
      dts.setCsvBlankOnZero(ckCvsBlankOnZero.isSelected());
      dts.savecsv(m_CSVfile);
      if (ckLanciaExcel.isSelected())
        lanciaExcel2();
    } catch (DatasetException e) {
      s_log.error("Errore export to CSV, err={}", e.getMessage(), e);
    }
    //    Dts2Csv csv = new Dts2Csv(dts);
    //    m_CSVfile = szFilNam.toString();
    //    csv.saveFile(m_CSVfile);
    //    if (cnt
    // rl.isLanciaExc())
    //      lanciaExcel2();
    String szMsg = String.format("Creato il file di export CSV : %s", m_CSVfile.toString());
    MessageDialog.messageDialog(AlertType.INFORMATION, szMsg);
    abilitaBottoni();
  }

  public void lanciaExcel2() {
    File fi = m_CSVfile.toFile();
    String sz = fi.getAbsolutePath();
    //    String szCmd = String.format("cmd /c start excel \"%s\"", sz);
    //    szCmd = String.format("\"%s\"", sz);
    ProcessBuilder pb = new ProcessBuilder();
    pb.command("cmd.exe", "/c", "start", "excel.exe", sz);
    pb.redirectErrorStream(true);
    int rc = -1;
    try {
      Process process = pb.start();
      process.getInputStream().transferTo(System.out);
      rc = process.waitFor();
    } catch (IOException e) {
      s_log.error("Errore lancio Excel: {}", e.getMessage(), e);
    } catch (InterruptedException e) {
      s_log.error("Interruzione lancio Excel: {}", e.getMessage(), e);
    }
    if (rc != 0)
      throw new RuntimeException("Start Excel failed rc=" + rc);
  }

  @SuppressWarnings("unused")
  private void checkDareValues(List<Object> item, TableRow<List<Object>> tableRow) {
    StringBuilder cssBackgSty = new StringBuilder();
    String styMod = "gold";
    Dataset dts = m_tbvf.getDataset();
    int nColDare = dts.getColumNo(EColsTableView.dare.toString());
    int nColAvere = dts.getColumNo(EColsTableView.avere.toString());
    if (item.size() > nColDare) {
      double currDare = (double) item.get(nColDare);
      double currAvere = (double) item.get(nColAvere);
      if (null != precDare && precDare.doubleValue() == currDare) {
        cssBackgSty.append("-fx-background-color: ") //
            .append(styMod) //
            .append(";");
      }
      if (null != precAvere && precAvere.doubleValue() == currAvere) {
        cssBackgSty.append("-fx-background-color: ") //
            .append(styMod) //
            .append(";");
      }
      precDare = currDare;
      precAvere = currAvere;
      if (cssBackgSty.length() > 0)
        tableRow.setStyle(cssBackgSty.toString());
    }
  }

  @Override
  public void forceClose() {
    if (null == lstage)
      return;
    if (Platform.isFxApplicationThread()) {
      lstage.close();
    } else {
      Platform.runLater(lstage::close);
    }
  }

}
