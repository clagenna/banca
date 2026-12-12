package sm.clagenna.banca.javafx;

import java.net.URL;
import java.util.ResourceBundle;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import lombok.Getter;
import lombok.Setter;
import sm.clagenna.banca.dati.Consts;
import sm.clagenna.banca.dati.DataModel;
import sm.clagenna.banca.dati.TreeitemCodStat;
import sm.clagenna.banca.dati.cds.CodStat;
import sm.clagenna.banca.sql.SqlGest;
import sm.clagenna.stdcla.javafx.IStartApp;
import sm.clagenna.stdcla.javafx.JFXUtils;
import sm.clagenna.stdcla.utils.AppProperties;
import sm.clagenna.stdcla.utils.Utils;

/**
 * <pre>
 * Test CodStat

1) Modifica
  modifica ed evidenza TreeView
  e chiusura della form ModTreeView !

2) cambio codice
  verificato cambio codice con clash
  verificato evidenzia nuovo elem nel tree

3) Inserimento
  verificato inserimento codice nuovo,
  rimane evidenziato il codice corrente + quello modificato precedentemente
4) cancellazione
 * </pre>
 */
public class ModTreeCodStat implements Initializable, IStartApp {

  private static final Logger s_log = LogManager.getLogger(ModTreeCodStat.class);

  public static final String  CSZ_FXMLNAME  = "ModTreeCodStat.fxml";
  private static final String BT_SAV_INSERT = "Inser.";
  private static final String BT_SAV_MODIF  = "Modif.";

  @FXML
  private Label     lbIdCodstat;
  @FXML
  private TextField txCd1;
  @FXML
  private TextField txCd2;
  @FXML
  private TextField txCd3;
  @FXML
  private Label     lbDescr;
  @FXML
  private TextField txDescr;
  @FXML
  private Button    btSalva;
  @FXML
  private Label     lbMessage;

  private AppProperties props;
  private Stage         lstage;
  @Getter @Setter
  private Scene         myScene;
  private DataModel     model;
  private CodStat       cdsPadre;
  @Getter @Setter
  private CodStat       cdsLavoro;
  private CodStat       cdsTree;
  private boolean       bSemaf;

  public ModTreeCodStat() {
    //
  }

  @Override
  public void initApp(AppProperties p_props) {
    model = DataModel.getInst();
    props = model.getProps();
    if (null == cdsLavoro)
      cdsLavoro = new CodStat();
    impostaForma(props);
  }

  private void impostaForma(AppProperties p_props) {
    lstage = null;
    if (myScene == null)
      myScene = btSalva.getScene();
    if (lstage == null && myScene != null)
      lstage = (Stage) myScene.getWindow();
    if (lstage == null) {
      s_log.error("Non trovo lo stage per ModTreeCodStat");
      return;
    }

    txCd1.textProperty().addListener((_, _, nv) -> changedCd1(nv));
    txCd2.textProperty().addListener((_, _, nv) -> changedCd2(nv));
    txCd3.textProperty().addListener((_, _, nv) -> changedCd3(nv));
    txDescr.textProperty().addListener((_, _, nv) -> changedDescr(nv));

    JFXUtils.readPosStage(lstage, p_props, Consts.PROP_POSVIEW_modcodstat);
    lstage.setOnHiding(_ -> {
      closeApp(props);
    });
    myScene.addEventFilter(KeyEvent.KEY_PRESSED, ev -> gestKey(ev));
    changeSkin();
    try {
      bSemaf = true;
      updateTxAllCds();
    } finally {
      bSemaf = false;
    }
  }

  private Object gestKey(KeyEvent ev) {
    // System.out.printf("ModTreeCodStat.gestKey(%s)\n", ev.toString());
    if (/* ev.isControlDown() && */ ev.getCode() == KeyCode.ENTER) {
      ev.consume();
      btSalvaClick(null);
    }
    return null;
  }

  /**
   * Aggiorna i campi della form con i valori correnti di {@link CodStat}
   * cdsLavoro
   */
  private void updateTxAllCds() {
    // System.out.printf("Real ModTreeCodStat(hash=%d)\n", hashCode() % 1023);
    // System.out.printf("ModTreeCodStat.updateTxAllCds(\"%s\")\n", cdsCurr.toStringEx());
    lbIdCodstat.setText(cdsLavoro.isInDB() ? Utils.formatLong((long) cdsLavoro.getIdCodStat()) : "-");
    txCd1.setText(String.valueOf(cdsLavoro.getCod1()));
    txCd2.setText(String.valueOf(cdsLavoro.getCod2()));
    txCd3.setText(String.valueOf(cdsLavoro.getCod3()));
    txDescr.setText(String.valueOf(cdsLavoro.getDescr()));
    btSalva.setText(cdsLavoro.isInDB() ? BT_SAV_MODIF : BT_SAV_INSERT);
    String sz = "** nessun nodo **";
    if (null != cdsLavoro) {
      cdsPadre = cdsLavoro.getPadre();
      if (null != cdsPadre)
        sz = cdsPadre.getCodice() + " " + cdsPadre.getDescr();
    }
    lbDescr.setText(sz);
    btSalva.setDisable( !cdsLavoro.isValid());
  }

  private Object changedCd1(String nv) {
    if (bSemaf || !checkNumeric(txCd1, nv))
      return null;
    try {
      bSemaf = true;
      txCd2.setText("");
      txCd3.setText("");
      cdsLavoro.assign(Integer.valueOf(nv), 0, 0);
      cercaCurrCodStat();
    } finally {
      bSemaf = false;
    }
    return null;
  }

  private Object changedCd2(String nv) {
    if (bSemaf || !checkNumeric(txCd2, nv))
      return null;
    try {
      bSemaf = true;
      txCd3.setText("");
      cdsLavoro.assign(cdsLavoro.getCod1(), Integer.valueOf(nv), 0);
      cercaCurrCodStat();
    } finally {
      bSemaf = false;
    }
    return null;
  }

  private Object changedCd3(String nv) {
    if (bSemaf || !checkNumeric(txCd3, nv))
      return null;
    try {
      bSemaf = true;
      cdsLavoro.assign(cdsLavoro.getCod1(), cdsLavoro.getCod2(), Integer.valueOf(nv));
      cercaCurrCodStat();
    } finally {
      bSemaf = false;
    }
    return null;
  }

  private Object changedDescr(String nv) {
    cdsLavoro.setDescr(nv);
    btSalva.setDisable( !cdsLavoro.isValid());
    return null;
  }

  // 06.02.04 => 06.02.03 trova lo stesso ?!?
  private void cercaCurrCodStat() {
    // System.out.printf("ModTreeCodStat.cercaCurrCodStat(%s)\n", null != cdsLavoro ? cdsLavoro.getCodice() : "*null*");
    Platform.runLater(() -> lbMessage.setText(""));
    // CodStat root = codStatData.getRoot();
    CodStat root = model.getCodStatData().getRoot();
    cdsTree = root.find(cdsLavoro);
    // verifico che non ce ne sia uno in root con quel codice, altrimenti lo rifiuto
    if (null != cdsTree) {
      // test di clash con codice gia' esistente
      if (cdsTree.getIdCodStat() != cdsLavoro.getIdCodStat()) {
        String szMsg = String.format("Esiste altro codice con %s", cdsTree.toStringEx());
        Platform.runLater(() -> lbMessage.setText(szMsg));
        btSalva.setDisable(true);
        return;
      }
    }
    // cod.statis. in cdsLavoro non e' presente all'interno del albero !
    btSalva.setDisable( !cdsLavoro.isValid());
    // descrizione del padre
    cdsPadre = cdsLavoro.getPadre();
    if (null != cdsPadre)
      cdsPadre = root.find(cdsPadre.getCodice());
    String szTreeDescr = "** nessun nodo **";
    if (null != cdsPadre)
      szTreeDescr = cdsPadre.getCodice() + " " + cdsPadre.getDescr();
    final String szDescrPadre = szTreeDescr;
    Platform.runLater(() -> lbDescr.setText(szDescrPadre));
    btSalva.setText(cdsLavoro.isInDB() ? BT_SAV_MODIF : "inser.");
  }

  @SuppressWarnings("unused")
  private void cercaCurrCodStatX() {
    cdsPadre = null;
    // CodStat root = codStatData.getRoot();
    CodStat root = model.getCodStatData().getRoot();
    // ---- descrizione Nodo corrente (se c'è)
    String szTreeDescr = "";
    cdsTree = root.find(cdsLavoro.getCodice());
    if (null != cdsTree)
      szTreeDescr = cdsTree.getDescr();
    final String szDescr = szTreeDescr;
    Platform.runLater(() -> txDescr.setText(szDescr));
    btSalva.setDisable( !cdsLavoro.isValid());
    // ---- descrizione del padre
    cdsPadre = cdsLavoro.getPadre();
    if (null != cdsPadre)
      cdsPadre = root.find(cdsPadre.getCodice());
    szTreeDescr = "** nessun nodo **";
    if (null != cdsPadre)
      szTreeDescr = cdsPadre.getCodice() + " " + cdsPadre.getDescr();
    final String szDescrPadre = szTreeDescr;
    Platform.runLater(() -> lbDescr.setText(szDescrPadre));
  }

  /**
   * Controlla che il testo sia numerico, se non lo è lo ripulisce e ritorna
   * false
   * 
   * @param tx
   *          TextField da controllare
   * @param nv
   *          nuovo valore da controllare
   * @return true se il testo è numerico, false altrimenti
   */
  private boolean checkNumeric(TextField tx, String nv) {
    if (null == nv || nv.length() == 0)
      return false;
    // System.out.printf("ModTreeCodStat.checkNumeric(\"%s\")\n", nv);
    if ( !Utils.isNumeric(nv)) {
      tx.setText(nv.replaceAll("[^\\d]", ""));
      return false;
    }
    return true;
  }

  @FXML
  private void btSalvaClick(ActionEvent event) {
    if (btSalva.isDisabled())
      return;
    // FIXME     qui e' da verificare se viene aggiornato l'insieme dei codici sotto model
    //    e sotto AnalizzaCodStat ...
    //    pare che non venga aggiornato il treeitemCodStat sotto AnalizzaCodStat
    //    dopo un inserimento/cancellazione/modifica di un nodo, quindi se si fa una ricerca con il nuovo codice non lo trova

    DataModel model = DataModel.getInst();
    SqlGest sqlg = (SqlGest) DataModel.getInst().getSqlgest();
    sqlg.setDbconn(model.getDbConn());
    TreeitemCodStat codStatData = model.getCodStatData();
    // modalita INSERIMENTO
    if (cdsLavoro.getIdCodStat() == 0) {
      codStatData.add(cdsLavoro);
      codStatData.refreshTreeItems(cdsLavoro);
      sqlg.insertCodStat(cdsLavoro);
      Platform.runLater(() -> lbIdCodstat.setText(String.valueOf(cdsLavoro.getIdCodStat())));
      model.firePropertyChange(Consts.EVT_TREECODSTAT_CHANGED, null, cdsLavoro);
      return;
    }
    // modalita MODIFICA
    codStatData.updateTreeItem(cdsLavoro);
    codStatData.refreshTreeItems(cdsLavoro);
    codStatData.updateCodStat(cdsLavoro, true);

    sqlg.updadetCodStat(cdsLavoro);
    model.firePropertyChange(Consts.EVT_TREECODSTAT_CHANGED, null, cdsLavoro);
  }

  @Override
  public void initialize(URL location, ResourceBundle resources) {
    // System.out.println("ModTreeCodStat.initialize()");
    //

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
    JFXUtils.savePosStage(lstage, p_props, Consts.PROP_POSVIEW_modcodstat);
  }

  @Override
  public void forceClose() {
    // nothing to do, the stage is closed by the caller
  }

}
