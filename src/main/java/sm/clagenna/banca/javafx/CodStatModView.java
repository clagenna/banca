package sm.clagenna.banca.javafx;

import java.net.URL;
import java.util.ResourceBundle;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Scene;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;
import lombok.Getter;
import lombok.Setter;
import sm.clagenna.banca.dati.Consts;
import sm.clagenna.banca.dati.DataModel;
import sm.clagenna.banca.dati.cds.CodStat;
import sm.clagenna.stdcla.javafx.IStartApp;
import sm.clagenna.stdcla.javafx.JFXUtils;
import sm.clagenna.stdcla.javafx.MessageDialog;
import sm.clagenna.stdcla.utils.AppProperties;
import sm.clagenna.stdcla.utils.Utils;

public class CodStatModView implements Initializable, IStartApp {
  private static final Logger  s_log         = LogManager.getLogger(CodStatModView.class);
  public static final String   CSZ_FXMLNAME  = "ModTreeCodStat.fxml";
  private static final String  BT_SAV_INSERT = "Inser.";
  private static final String  BT_SAV_MODIF  = "Modif.";
  private static final Pattern s_patCodStat  = Pattern.compile("^\\d{1,2}(?:\\.\\d{1,2}){0,5}$");

  @FXML
  private Label     lbIdCodstat;
  @FXML
  private TextField txCdstat;
  @FXML
  private Button    btSalva;
  @FXML
  private Label     lbDescrPadre;
  @FXML
  private TextField txDescr;
  @FXML
  private Label     lbMessage;

  private DataModel     model;
  private AppProperties props;
  private Stage         lstage;
  @Getter @Setter
  private Scene         myScene;
  @Getter @Setter
  private CodStat       cdsLavoro;
  @Getter @Setter
  private boolean       modeModifica;
  private AtomicBoolean semaModificaCds;

  public CodStatModView() {
    //
  }

  @Override
  public void initApp(AppProperties p_props) {
    model = DataModel.getInst();
    props = model.getProps();
    semaModificaCds = new AtomicBoolean(false);
    if (null == cdsLavoro)
      cdsLavoro = new CodStat();
    impostaForma(props);
    if (lstage != null)
      lstage.setOnCloseRequest(_ -> {
        closeApp(props);
      });
    JFXUtils.readPosStage(lstage, p_props, Consts.PROP_POSVIEW_modcodstat);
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
    txCdstat.setText(cdsLavoro.getCodice());
    txCdstat.setEditable(true);
    if (cdsLavoro.getPadre() != null) {
      lbDescrPadre.setText(cdsLavoro.getPadre() != null ? cdsLavoro.getPadre().getDescr() : "");
    } else {
      lbDescrPadre.setText("");
    }
    //     if (bInsMode) {
    txCdstat.setOnKeyPressed(e -> {
      if (e.getSource() == txCdstat && e.getCode() == KeyCode.ENTER)
        setCodStat(txCdstat.getText()); // (1)
    });
    txCdstat.focusedProperty().addListener((_, _, newVal) -> {
      if ( !newVal) {
        setCodStat(txCdstat.getText()); // (2)
      }
    });
    txCdstat.requestFocus();
    //    } else
    //      txDescr.requestFocus();

    txDescr.setText(cdsLavoro.getDescr());
    if (modeModifica && cdsLavoro.isInDB()) {
      lbIdCodstat.setText(String.valueOf(cdsLavoro.getIdCodStat()));
      btSalva.setText(BT_SAV_MODIF);
    } else {
      lbIdCodstat.setText("Nuovo");
      btSalva.setText(BT_SAV_INSERT);
    }
  }

  private void setCodStat(String pszCds) {
    if ( !semaModificaCds.compareAndSet(false, true)) {
      System.out.println("2) setCodStat.null op");
      // modificaCds.set(false);
      return;
    }
    lbMessage.setText(null);
    btSalva.setDisable(true);
    try {
      Matcher m = s_patCodStat.matcher(pszCds);
      if ( !m.matches()) {
        String szMsg = "Codice Statistico non valido: " + pszCds;
        MessageDialog.messageDialog(AlertType.WARNING, "Codice Statistico non valido: " + pszCds);
        lbMessage.setText(szMsg);
        txCdstat.requestFocus();
        return;
      }
      String sz = CodStat.normalizza(pszCds);
      // cdsLavoro.setCodice(sz);
      txCdstat.setText(sz);
      lbMessage.setText(null);
      btSalva.setDisable(false);
    } finally {
      semaModificaCds.set(false);
      // System.out.printf("4) Exit setCodStat(\"%s\")\n", semaModificaCds.get());
    }
  }

  @FXML
  void btSalvaClick(ActionEvent event) {
    // System.out.printf("ModTreeCodStat.btSalvaClick(\"%s\")\n", cdsLavoro.getCodice());
    if (modeModifica && cdsLavoro.isInDB())
      salvaModifiedCodStat();
    else
      salvaNewCodStat();
  }

  /**
   * Scrive sul tree il nuovo codice statistico, copiando eventuali figli del
   * nodo cdsLavoro nel nuovo nodo lcds e cancellando il vecchio cdsLavoro
   */
  private void salvaNewCodStat() {
    System.out.println("CodStatModView.salvaNewCodStat()");
    CodStat radiceCds = model.getRadiceCds();
    // 1) verifico che il codice statistico non sia già presente nel tree
    // 1) codifico il codstat modificato
    String szCodStatDest = CodStat.normalizza(txCdstat.getText());
    String szDescrDest = txDescr.getText();
    if ( !Utils.isValue(szCodStatDest)) {
      MessageDialog.messageDialog(AlertType.WARNING, "Non è stato inserito il codice statistico");
      return;
    }
    if ( !Utils.isValue(szDescrDest)) {
      MessageDialog.messageDialog(AlertType.WARNING, "Non è stata fornita la descrizione del codice statistico");
      return;
    }
    // 2) verifico che non sia presente il szCodStatDest nel tree
    CodStat trov = null;
    if ( !szCodStatDest.equals(cdsLavoro.getCodice()))
      trov = radiceCds.find(szCodStatDest);
    if (trov != null) {
      MessageDialog.messageDialog(AlertType.WARNING, "Il codice statistico " + szCodStatDest + " è già presente nel tree");
      return;
    }
    // 3) creo il nuovo nodo con il nuovo codice e la nuova descrizione
    CodStat lcds = new CodStat(cdsLavoro.getIdCodStat(), szCodStatDest, szDescrDest);
    lcds.setRadice(radiceCds);
    lcds.setModified(true);
    lcds.costruisciPadre(radiceCds); // questo metodo aggiunge il nuovo nodo al padre corretto e lo inserisce nel tree
    lcds.addAvere(cdsLavoro.getAvere());
    lcds.addDare(cdsLavoro.getDare());

    model.firePropertyChange(Consts.EVT_TREECODSTAT_CHANGED, null, lcds);
    closeWindow();
  }

  /**
   * Scrive sul tree il nuovo codice statistico modificato, spostando eventuali
   * figli del nodo cdsLavoro nel nuovo nodo lcds e cancellando il vecchio
   * cdsLavoro
   */
  private void salvaModifiedCodStat() {
    CodStat radiceCds = model.getRadiceCds();
    // 1) codifico il codstat modificato
    String szCodStatDest = CodStat.normalizza(txCdstat.getText());
    String szDescrDest = txDescr.getText();
    if ( !Utils.isValue(szCodStatDest)) {
      MessageDialog.messageDialog(AlertType.WARNING, "Non è stato inserito il codice statistico");
      return;
    }
    if ( !Utils.isValue(szDescrDest)) {
      MessageDialog.messageDialog(AlertType.WARNING, "Non è stata fornita la descrizione del codice statistico");
      return;
    }
    // 2) verifico che non sia presente il szCodStatDest nel tree
    CodStat trov = null;
    if ( !szCodStatDest.equals(cdsLavoro.getCodice()))
      trov = radiceCds.find(szCodStatDest);
    if (trov != null) {
      MessageDialog.messageDialog(AlertType.WARNING, "Il codice statistico " + szCodStatDest + " è già presente nel tree");
      return;
    }
    // 3) creo il nuovo nodo con il nuovo codice e la nuova descrizione
    CodStat lcds = new CodStat(cdsLavoro.getIdCodStat(), szCodStatDest, szDescrDest);
    lcds.setRadice(radiceCds);
    lcds.setModified(true);
    lcds.costruisciPadre(radiceCds);
    lcds.addAvere(cdsLavoro.getAvere());
    lcds.addDare(cdsLavoro.getDare());
    if (cdsLavoro.hasFigli()) {
      CodStat[] liFigli = cdsLavoro.getFigli().toArray(new CodStat[0]);
      for (CodStat cds : liFigli)
        lcds.spostaNodo(cds, lcds);
    }
    radiceCds.delete(cdsLavoro);

    // System.out.println(radiceCds.toTreeString());
    model.firePropertyChange(Consts.EVT_TREECODSTAT_CHANGED, null, lcds);
    closeWindow();
  }

  private void closeWindow() {
    closeApp(props);
    if (lstage != null)
      lstage.close();
    lstage = null;
    myScene = null;
  }

  @Override
  public void changeSkin() {
    URL mainCSS = model.getMainCSS();
    if (null == mainCSS || null == myScene)
      return;
    myScene.getStylesheets().clear();
    myScene.getStylesheets().add(mainCSS.toExternalForm());
  }

  @Override
  public void closeApp(AppProperties p_props) {
    JFXUtils.savePosStage(lstage, props, Consts.PROP_POSVIEW_modcodstat);
  }

  @Override
  public void forceClose() {
    closeWindow();
  }

  @Override
  public void initialize(URL location, ResourceBundle resources) {
    // TODO Auto-generated method stub

  }

}
