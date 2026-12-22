package sm.clagenna.banca.javafx;

import java.awt.Desktop;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Modality;
import javafx.stage.Stage;
import lombok.Getter;
import lombok.Setter;
import sm.clagenna.banca.dati.Consts;
import sm.clagenna.banca.dati.DataModel;
import sm.clagenna.banca.dati.GuessCodStat;
import sm.clagenna.banca.dati.cds.CodStat;
import sm.clagenna.banca.dati.csv.CsvFileContainer;
import sm.clagenna.banca.dati.csv.CsvImpFile;
import sm.clagenna.banca.dati.llm.AnalizzaCodStats;
import sm.clagenna.banca.sql.ISQLGest;
import sm.clagenna.banca.sql.SqlGestFactory;
import sm.clagenna.stdcla.javafx.IStartApp;
import sm.clagenna.stdcla.javafx.JFXUtils;
import sm.clagenna.stdcla.javafx.MessageDialog;
import sm.clagenna.stdcla.sql.DBConn;
import sm.clagenna.stdcla.utils.AppProperties;
import sm.clagenna.stdcla.utils.ParseData;
import sm.clagenna.stdcla.utils.Utils;

public class GuessCodStatView implements Initializable, IStartApp, PropertyChangeListener {
  private static final Logger s_log = LogManager.getLogger(GuessCodStatView.class);

  public static final String  CSZ_FXMLNAME     = "GuessCodStatView.fxml";
  private static final String PROP_POS_GCDVIEW = "gcdstview";
  //  private static final String CSZ_PROP_POS_X        = "gcdstview.x";
  //  private static final String CSZ_PROP_POS_Y        = "gcdstview.y";
  //  private static final String CSZ_PROP_DIM_X        = "gcdstview.lx";
  //  private static final String CSZ_PROP_DIM_Y        = "gcdstview.ly";
  private static final String CSZ_PROP_COL_Id       = "gcdstview.colId";
  private static final String CSZ_PROP_COL_Tipo     = "gcdstview.colTipo";
  private static final String CSZ_PROP_COL_Dtmov    = "gcdstview.colDtmov";
  private static final String CSZ_PROP_COL_Dare     = "gcdstview.colDare";
  private static final String CSZ_PROP_COL_Avere    = "gcdstview.colAvere";
  private static final String CSZ_PROP_COL_Cardid   = "gcdstview.colCardid";
  private static final String CSZ_PROP_COL_Descr    = "gcdstview.colDescr";
  private static final String CSZ_PROP_COL_Codstat  = "gcdstview.colCodstat";
  private static final String CSZ_PROP_COL_Descrcds = "gcdstview.colDescrcds";
  private static final String CSZ_PROP_COL_Assigned = "gcdstview.colAssigned";

  @FXML
  protected TextField                        txParola;
  @FXML
  protected ComboBox<Integer>                cbAnnoComp;
  @FXML
  protected DatePicker                       txDtDa;
  @FXML
  protected DatePicker                       txDtA;
  @FXML
  protected CheckBox                         ckScartaDescr;
  @FXML
  private Button                             btCerca;
  @FXML
  private Button                             btSalva;
  @FXML
  private Button                             btAssignCodStat;
  @FXML
  private Label                              lbAssignCodStat;
  @FXML
  private Label                              lbMsg;
  @FXML
  private TableView<GuessCodStat>            tblview;
  @FXML
  private TableColumn<GuessCodStat, String>  colId;
  @FXML
  private TableColumn<GuessCodStat, String>  colTipo;
  @FXML
  private TableColumn<GuessCodStat, String>  colDtmov;
  @FXML
  private TableColumn<GuessCodStat, String>  colDare;
  @FXML
  private TableColumn<GuessCodStat, String>  colAvere;
  @FXML
  private TableColumn<GuessCodStat, String>  colCardid;
  @FXML
  private TableColumn<GuessCodStat, String>  colDescr;
  @FXML
  private TableColumn<GuessCodStat, String>  colCodstat;
  @FXML
  private TableColumn<GuessCodStat, String>  colDescrcds;
  @FXML
  private TableColumn<GuessCodStat, Boolean> colAssigned;

  @Getter @Setter
  private Scene            myScene;
  private Stage            lstage;
  private LoadBancaMainApp m_appmain;
  private DataModel        model;
  private DBConn           dbconn;
  private ISQLGest         m_db;
  private AppProperties    mainProps;
  private Integer          m_annoComp;
  private boolean          bSemaf;
  private CodStat          m_codStatSel;
  private AnalizzaCodStats m_tbvf;
  private Parent           cercaCodStatForm;

  public GuessCodStatView() {
    //
  }

  @Override
  public void initialize(URL location, ResourceBundle resources) {
    //

  }

  @Override
  public void initApp(AppProperties p_props) {
    m_appmain = LoadBancaMainApp.getInst();
    m_appmain.addGuessCodeStatView(this);
    mainProps = m_appmain.getProps();
    model = DataModel.getInst();
    model.addPropertyChangeListener(this);
    dbconn = model.getDbConn();
    m_db = SqlGestFactory.get(dbconn.getServerId());
    m_db.setDbconn(dbconn);

    impostaForma(mainProps);
    caricaComboAnno();
    buildTableView();
    // txParola.textProperty().addListener((obj, old, nv) -> txParolaSel(obj, old, nv));

    if (lstage != null)
      lstage.setOnCloseRequest(_ -> {
        closeApp(mainProps);
      });

  }

  private void impostaForma(AppProperties p_props) {
    lstage = null;
    if (myScene == null)
      myScene = tblview.getScene();
    if (lstage == null && myScene != null)
      lstage = (Stage) myScene.getWindow();
    if (lstage == null) {
      s_log.error("Non trovo lo stage per CodStatView");
      return;
    }
    JFXUtils.readPosStage(lstage, p_props, PROP_POS_GCDVIEW);
    changeSkin();
    myScene.addEventFilter(KeyEvent.KEY_PRESSED, ev -> gestKey(ev));
  }

  private void caricaComboAnno() {
    List<Integer> li = m_db.getListAnni();
    cbAnnoComp.getItems().clear();
    cbAnnoComp.getItems().add((Integer) null);
    cbAnnoComp.getItems().addAll(li);
  }

  @FXML
  void cbAnnoComp_Click(ActionEvent event) {
    m_annoComp = cbAnnoComp.getSelectionModel().getSelectedItem();
    if ( !Utils.isValue(m_annoComp))
      return;
    LocalDateTime dtDa = LocalDateTime.of(m_annoComp, 1, 1, 0, 0);
    LocalDateTime dtA = LocalDateTime.of(m_annoComp, 12, 31, 23, 59);
    txDtDa.setValue(dtDa.toLocalDate());
    txDtA.setValue(dtA.toLocalDate());
  }

  private Object gestKey(KeyEvent ev) {
    // System.out.printf("ResultView.gestKey(%s)\n", ev.toString());
    switch (ev.getCode()) {
      case ENTER:
        if (ev.isShiftDown()) {
          ev.consume();
          btSalvaClick(null);
          break;
        }
        if (txParola.isFocused()) {
          ev.consume();
          btCercaClick(null);
          break;
        }
        if (cbAnnoComp.isFocused()) {
          ev.consume();
          btCercaClick(null);
          break;
        }
        break;

      case ADD:
      case PLUS:
        if (tblview.isFocused()) {
          ev.consume();
          caricaCercaCodStat();
        }
        break;

      default:
        break;
    }

    return null;
  }

  private Object tblRigaKeyPressed(KeyEvent e) {
    // System.out.printf("ProvaGuess.tblRigaKeyPressed(%s)\n", e.toString());
    // if ( e.isShiftDown() || e.isControlDown() || e.isAltDown())
    //   return null;
    switch (e.getCode()) {
      case ADD:
      case PLUS:
        e.consume();
        caricaCercaCodStat();
        break;

      case KeyCode.V:
        e.consume();
        tblview.getSelectionModel().getSelectedItems().stream().forEach(s -> s.setAssigned(true));
        break;

      default:
        break;
    }
    return null;
  }

  private void caricaCercaCodStat() {
    System.out.println("GuessCodStatView.caricaCercaCodStat(init)");
    if (null != cercaCodStatForm)
      return;
    try {
      System.out.println("GuessCodStatView.caricaCercaCodStat(create)");
      FXMLLoader fxmll = new FXMLLoader(getClass().getResource(CercaCodStat.CSZ_FXMLNAME));
      cercaCodStatForm = fxmll.load();
      Scene scene = new Scene(cercaCodStatForm);
      Stage stage = new Stage();
      stage.setScene(scene);
      stage.initModality(Modality.NONE);
      stage.initOwner(lstage);
      stage.setOnCloseRequest(_ -> {
        cercaCodStatForm = null;

      });
      stage.show();
      CercaCodStat figlio = fxmll.getController();
      model.setPadreCercaCodstat(myScene);
      figlio.initApp(mainProps);

      ObservableList<GuessCodStat> li = tblview.getSelectionModel().getSelectedItems();
      if (null == li || li.size() == 0) {
        s_log.warn("Sparita la selezione per l'assegnamento di {}", m_codStatSel);
        return;
      }

    } catch (Exception e) {
      s_log.error("Errore caricamento CercaCodStat, msg = {}", e.getMessage(), e);
    }
  }

  private void buildTableView() {
    buildColumsTableView();
    if (null != m_tbvf) {
      var dati = m_tbvf.getDati();
      tblview.getItems().addAll(dati);
    }
    // System.out.println("Fine buildTableView()");
  }

  private void buildColumsTableView() {
    // System.out.println("GuessCodStatView.initTableView()");
    // String cssAlignL = "-fx-alignment: center-left;";
    String cssAlignR = "-fx-alignment: center-right;";

    tblview.getItems().clear();
    tblview.getColumns().clear();

    colId = new TableColumn<GuessCodStat, String>("Id");
    colId.setCellValueFactory(param -> {
      Number vv = param.getValue().getId();
      var newval = formattaCella(vv);
      var cel = new SimpleStringProperty();
      cel.set(newval);
      return cel;
    });
    colId.setStyle(cssAlignR);
    tblview.getColumns().add(colId);

    colTipo = new TableColumn<GuessCodStat, String>("Tipo");
    colTipo.setCellValueFactory(celldata -> celldata.getValue().propertyTipo());
    tblview.getColumns().add(colTipo);

    colDtmov = new TableColumn<GuessCodStat, String>("Dt. mov.");
    colDtmov.setCellValueFactory(param -> {
      var vv = param.getValue().getDtmov();
      var newval = ParseData.formatDate(vv);
      var cel = new SimpleStringProperty();
      cel.set(newval);
      return cel;
    });
    colDtmov.setStyle(cssAlignR);
    tblview.getColumns().add(colDtmov);

    colDare = new TableColumn<GuessCodStat, String>("Dare");
    colDare.setCellValueFactory(param -> {
      Number vv = param.getValue().getDare();
      var newval = formattaCella(vv);
      var cel = new SimpleStringProperty();
      cel.set(newval);
      return cel;
    });
    colDare.setStyle(cssAlignR);
    tblview.getColumns().add(colDare);

    colAvere = new TableColumn<GuessCodStat, String>("Avere");
    colAvere.setCellValueFactory(param -> {
      Number vv = param.getValue().getAvere();
      var newval = formattaCella(vv);
      var cel = new SimpleStringProperty();
      cel.set(newval);
      return cel;
    });
    colAvere.setStyle(cssAlignR);
    tblview.getColumns().add(colAvere);

    colCardid = new TableColumn<GuessCodStat, String>("Card. Id");
    colCardid.setCellValueFactory(celldata -> celldata.getValue().propertyCardid());
    tblview.getColumns().add(colCardid);

    colDescr = new TableColumn<GuessCodStat, String>("Descrizione");
    colDescr.setCellValueFactory(celldata -> celldata.getValue().propertyDescr());
    tblview.getColumns().add(colDescr);

    colCodstat = new TableColumn<GuessCodStat, String>("Cod. Stat.");
    colCodstat.setCellValueFactory(celldata -> celldata.getValue().propertyCodstat());
    tblview.getColumns().add(colCodstat);

    colDescrcds = new TableColumn<GuessCodStat, String>("Descr Statis.");
    colDescrcds.setCellValueFactory(celldata -> celldata.getValue().propertyDescrcds());
    tblview.getColumns().add(colDescrcds);

    colAssigned = new TableColumn<GuessCodStat, Boolean>("Assegnare");
    colAssigned.setCellValueFactory(celldata -> celldata.getValue().propertyAssigned());
    tblview.getColumns().add(colAssigned);

    colCodstat.setCellFactory(TextFieldTableCell.forTableColumn());
    colAssigned.setCellFactory(_ -> new CheckBoxTableCell<>());
    colCodstat.setEditable(true);
    colAssigned.setEditable(true);

    colCodstat.setOnEditCommit((TableColumn.CellEditEvent<GuessCodStat, String> t) -> { //
      var row = t.getTableView().getItems().get(t.getTablePosition().getRow());
      String szCodst = t.getNewValue();
      CodStat cds = model.getRadiceCds().find(szCodst);
      if (null != cds) {
        row.setCodstat(szCodst);
        assegnaCodStatAiSelected(cds);
        accettaSel_click(null);
      } else {
        MessageDialog.messageDialog(AlertType.WARNING, "Codice Statistico " + szCodst + " non trovato");
      }
    });
    colAssigned.setOnEditCommit((TableColumn.CellEditEvent<GuessCodStat, Boolean> t) -> { //
      var row = t.getTableView().getItems().get(t.getTablePosition().getRow());
      row.setAssigned(t.getNewValue());
    });

    tblview.setEditable(true);
    tblview.setRowFactory(_ -> new TableRow<GuessCodStat>() {
      @Override
      public void updateItem(GuessCodStat item, boolean empty) {
        super.updateItem(item, empty);
        if (item == null || empty) {
          setStyle("");
          return;
        }
        String cssForegSty = "-fx-text-fill: black;";
        StringBuilder cssBackgSty = new StringBuilder();
        String styMod = "gold";
        if ( (item.isModified() || item.isAssigned()) && !isSelected()) {
          if (item.isAssigned())
            styMod = "lightgreen";
          cssBackgSty //
              .append(cssForegSty) //
              .append("-fx-background-color: ") //
              .append(styMod) //
              .append(";");
          setStyle(cssBackgSty.toString());
          // System.out.printf("GuessCodStatView.initTableView(%s)\n", cssBackgSty.toString());
        } else
          setStyle("");
      }
    });

    setWidthColums();
  }

  private void setWidthColums() {
    double vv;
    vv = mainProps.getDoubleProperty(CSZ_PROP_COL_Id, -1);
    if (vv > 0)
      colId.setPrefWidth(vv);
    vv = mainProps.getDoubleProperty(CSZ_PROP_COL_Tipo, -1);
    if (vv > 0)
      colTipo.setPrefWidth(vv);
    vv = mainProps.getDoubleProperty(CSZ_PROP_COL_Dtmov, -1);
    if (vv > 0)
      colDtmov.setPrefWidth(vv);
    vv = mainProps.getDoubleProperty(CSZ_PROP_COL_Dare, -1);
    if (vv > 0)
      colDare.setPrefWidth(vv);
    vv = mainProps.getDoubleProperty(CSZ_PROP_COL_Avere, -1);
    if (vv > 0)
      colAvere.setPrefWidth(vv);
    vv = mainProps.getDoubleProperty(CSZ_PROP_COL_Cardid, -1);
    if (vv > 0)
      colCardid.setPrefWidth(vv);
    vv = mainProps.getDoubleProperty(CSZ_PROP_COL_Descr, -1);
    if (vv > 0)
      colDescr.setPrefWidth(vv);
    vv = mainProps.getDoubleProperty(CSZ_PROP_COL_Codstat, -1);
    if (vv > 0)
      colCodstat.setPrefWidth(vv);
    vv = mainProps.getDoubleProperty(CSZ_PROP_COL_Descrcds, -1);
    if (vv > 0)
      colDescrcds.setPrefWidth(vv);
    vv = mainProps.getDoubleProperty(CSZ_PROP_COL_Assigned, -1);
    if (vv > 0)
      colAssigned.setPrefWidth(vv);
  }

  private void assegnaCodStatAiSelected(CodStat newValue) {
    Platform.runLater(() -> tblview //
        .getSelectionModel() //
        .getSelectedItems() //
        .forEach(s -> {
          s.setCodstat(newValue.getCodice());
          s.setAssigned(true);
        }) //
    );

  }

  private String formattaCella(Object p_o) {
    if (p_o == null)
      return "**null**";
    String szCls = p_o.getClass().getSimpleName();
    switch (szCls) {
      case "String":
        return p_o.toString();
      case "Integer":
        if ((Integer) p_o == 0)
          return "";
        return Utils.s_fmtInt.format(p_o);
      case "Float":
        if ((Float) p_o == 0)
          return "";
        return Utils.s_fmtDbl.format( ((Float) p_o).doubleValue());
      case "Double":
        if ((Double) p_o == 0)
          return "";
        // return Utils.formatDouble((Double) p_o);
        return Utils.s_fmtDbl.format(p_o);
    }
    return p_o.toString();
  }

  @FXML
  private void btCercaClick(ActionEvent event) {
    if (bSemaf)
      return;
    bSemaf = true;
    Platform.runLater(() -> lbMsg.setText("Cerco di indovinare i Codici Statistici ..."));
    saveDimCols(mainProps);
    creaTableResultThread();
    abilitaBottoni();
  }

  @FXML
  private void btSalvaClick(ActionEvent event) {
    s_log.debug("GuessCodStatView.btSalvaClick()");
    List<GuessCodStat> li = tblview.getItems().stream().filter(s -> s.isAssigned()).collect(Collectors.toList());
    m_tbvf.saveSuDb(li);
    btCercaClick(null);
  }

  @FXML
  private void ckScartaDescrClick(ActionEvent event) {
    if (bSemaf)
      return;
    try {
      model.setDoScartaDescr(ckScartaDescr.isSelected());
      bSemaf = true;
      Platform.runLater(() -> lbMsg.setText("Cerco di indovinare i Codici Statistici ..."));
      saveDimCols(mainProps);
      creaTableResultThread();
    } finally {
      bSemaf = false;
    }
  }

  private void abilitaBottoni() {
    boolean bv = true;
    bSemaf = false;
    btCerca.setDisable( !bv);
    btAssignCodStat.setDisable( !Utils.isValue(m_codStatSel));
    if (bv) {
      ObservableList<GuessCodStat> li = tblview.getItems();
      bv = li != null && li.size() > 2;
      // btExportCsv.setDisable( !bv);
    }
  }

  private void creaTableResultThread() {
    // System.out.println("creaTableResultThread()");
    m_tbvf = new AnalizzaCodStats(m_appmain);
    m_tbvf.setParola(txParola.getText());
    LocalDateTime dtDa = txDtDa.getValue() != null ? txDtDa.getValue().atStartOfDay() : null;
    LocalDateTime dtA = txDtA.getValue() != null ? txDtA.getValue().atStartOfDay() : null;
    m_tbvf.setDtDa(dtDa);
    m_tbvf.setDtA(dtA);
    ExecutorService backGrService = Executors.newFixedThreadPool(1);
    Platform.runLater(() -> {
      lstage.getScene().setCursor(Cursor.WAIT);
      btCerca.setDisable(true);
    });

    try {
      m_tbvf.setOnRunning(_ -> {
        s_log.debug("Cerca CodStat task running...");
      });
      m_tbvf.setOnSucceeded(_ -> {
        s_log.debug("Cerca CodStat task Finished!");
        Platform.runLater(() -> {
          lstage.getScene().setCursor(Cursor.DEFAULT);
          btCerca.setDisable(false);
          bSemaf = false;
        });
      });
      m_tbvf.setOnFailed(_ -> {
        s_log.debug("Cerca CodStat task failure");
        Exception ex = (Exception) m_tbvf.getException();
        s_log.error("Errore nel backgrnd Task", ex);
        Platform.runLater(() -> {
          lstage.getScene().setCursor(Cursor.DEFAULT);
          btCerca.setDisable(false);
          bSemaf = false;
        });
      });
      backGrService.execute(m_tbvf);
    } catch (Exception e) {
      s_log.error("Errore task TableViewFiller");
    }
    backGrService.shutdown();

    // Context menu accetta tutti
    MenuItem mi1 = new MenuItem("Accetta Tutti");
    mi1.setOnAction((ActionEvent _) -> {
      accettaTutti_click(null);
    });
    MenuItem mi2 = new MenuItem("Rifiuta Tutti");
    mi2.setOnAction((ActionEvent _) -> {
      rifiutaTutti_click(null);
    });
    MenuItem mi3 = new MenuItem("Accetta Selezione");
    mi3.setOnAction((ActionEvent _) -> {
      accettaSel_click(null);
    });
    MenuItem mi4 = new MenuItem("Vedi File CSV");
    mi4.setOnAction((ActionEvent _) -> {
      vediFileCSV_click(null);
    });
    MenuItem mi5 = new MenuItem("Copia riga selezionata");
    mi5.setOnAction((ActionEvent _) -> {
      copiaRigaSel_click(null);
    });
    ContextMenu menu = new ContextMenu();
    menu.getItems().addAll(mi3, mi1, mi2, mi4, mi5);
    // liBanca.setContextMenu(menu);
    tblview.setContextMenu(menu);

    tblview.setRowFactory(_ -> new TableRow<GuessCodStat>() {
      {
        setOnMouseClicked(ev -> {
          if (isEmpty())
            return;
          if (ev.getClickCount() == 2) {
            riga_dblclick();
          }
        });
      }
    });
    tblview.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
    // passo al eventHandler per avere la KEY_TYPED che e' indipendente dalla tastiera in uso
    // tblview.setOnKeyPressed(e -> tblRigaKeyPressed(e));
    tblview.addEventHandler(KeyEvent.KEY_PRESSED, e -> tblRigaKeyPressed(e));
  }

  private void accettaTutti_click(Object object) {
    tblview.getItems().forEach(s -> s.setAssigned(true));
    Platform.runLater(() -> tblview.refresh());
  }

  private void rifiutaTutti_click(Object object) {
    tblview.getItems().forEach(s -> s.setAssigned(false));
    Platform.runLater(() -> tblview.refresh());
  }

  private void accettaSel_click(Object object) {
    tblview.getSelectionModel().getSelectedItems().forEach(s -> s.setAssigned(true));
    Platform.runLater(() -> tblview.refresh());
  }

  private void vediFileCSV_click(Object object) {
    GuessCodStat row = tblview.getSelectionModel().getSelectedItem();
    if (null == row) {
      s_log.warn("Nessuna riga selezionata per vedere il file CSV");
      return;
    }
    Integer iif = row.getIdfile();
    CsvFileContainer contFi = model.getContCsv();
    CsvImpFile imf = contFi.getFromIndex(iif);
    if (null == imf) {
      s_log.error("Non trovo il file CSV per idfile={}", iif);
      MessageDialog.messageDialog(AlertType.WARNING, "Non trovo il file CSV per idfile=" + iif);
      return;
    }
    Path it = imf.fullPath(model.getLastDir());
    // System.out.println("Ctx menu: path="+it);
    try {
      if (Desktop.isDesktopSupported()) {
        s_log.info("Apro il documento {}", imf.getFileName());
        Desktop.getDesktop().open(it.toFile());
      } else {
        s_log.error("Desktop not supported");
      }
    } catch (IOException e) {
      s_log.error("Desktop launch error:{}", e.getMessage(), e);
    }

  }

  private void copiaRigaSel_click(Object object) {
    GuessCodStat row = tblview.getSelectionModel().getSelectedItem();
    if (null == row) {
      s_log.warn("Nessuna riga selezionata per copiare");
      return;
    }
    StringBuilder sb = new StringBuilder();
    sb.append(row.getId()).append("\t");
    sb.append(row.getTipo()).append("\t");
    sb.append(ParseData.formatDate(row.getDtmov())).append("\t");
    sb.append(row.getDare()).append("\t");
    sb.append(row.getAvere()).append("\t");
    sb.append(row.getCardid()).append("\t");
    sb.append(row.getDescr()).append("\t");
    sb.append(row.getCodstat()).append("\t");
    sb.append(row.getDescrcds()).append("\t");
    sb.append(row.isAssigned());
    String sz = sb.toString();
    Utils.copyToClipboard(sz);
  }

  private void riga_dblclick() {
    System.out.println("GuessCodStatView.riga_dblclick()");
  }

  @FXML
  void btMostraCodStatClick(ActionEvent event) {
    LoadBancaController cntr = (LoadBancaController) m_appmain.getController();
    cntr.mnuConfMostraCodStatClick(event);
  }

  @FXML
  void btAssignCodStatClick(ActionEvent event) {
    if ( !Utils.isValue(m_codStatSel))
      return;
    // System.out.println("GuessCodStatView.btAssignCodStatClick()");

    ObservableList<GuessCodStat> li = tblview.getSelectionModel().getSelectedItems();
    if (null == li || li.size() == 0) {
      s_log.warn("Nessun record selezionato per l'assegnamento di {}", m_codStatSel);
      return;
    }
    Platform.runLater(() -> {
      lstage.getScene().setCursor(Cursor.WAIT);
      btAssignCodStat.setDisable(true);
    });
    assegnaCodStatAiSelected(m_codStatSel);
    Platform.runLater(() -> {
      lstage.getScene().setCursor(Cursor.DEFAULT);
      btAssignCodStat.setDisable(false);
    });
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
    model.removePropertyChangeListener(this);
    m_appmain.removeGuessCodStatView(this);
    if (myScene == null) {
      s_log.error("Il campo Scene risulta = **null**");
      return;
    }
    JFXUtils.savePosStage(lstage, p_props, PROP_POS_GCDVIEW);
    saveDimCols(p_props);

  }

  private void saveDimCols(AppProperties p_props) {
    p_props.setProperty(CSZ_PROP_COL_Id, Double.valueOf(colId.getWidth()).intValue());
    p_props.setProperty(CSZ_PROP_COL_Tipo, Double.valueOf(colTipo.getWidth()).intValue());
    p_props.setProperty(CSZ_PROP_COL_Dtmov, Double.valueOf(colDtmov.getWidth()).intValue());
    p_props.setProperty(CSZ_PROP_COL_Dare, Double.valueOf(colDare.getWidth()).intValue());
    p_props.setProperty(CSZ_PROP_COL_Avere, Double.valueOf(colAvere.getWidth()).intValue());
    p_props.setProperty(CSZ_PROP_COL_Cardid, Double.valueOf(colCardid.getWidth()).intValue());
    p_props.setProperty(CSZ_PROP_COL_Descr, Double.valueOf(colDescr.getWidth()).intValue());
    p_props.setProperty(CSZ_PROP_COL_Codstat, Double.valueOf(colCodstat.getWidth()).intValue());
    p_props.setProperty(CSZ_PROP_COL_Descrcds, Double.valueOf(colDescrcds.getWidth()).intValue());
    p_props.setProperty(CSZ_PROP_COL_Assigned, Double.valueOf(colAssigned.getWidth()).intValue());
  }

  @Override
  public void propertyChange(PropertyChangeEvent evt) {
    // System.out.printf("ResultView.propertyChange(\"%s=%s\")\n", evt.getPropertyName(), evt.getNewValue().toString());
    String szEvt = evt.getPropertyName();
    switch (szEvt) {

      case Consts.EVT_CHANGESKIN:
        changeSkin();
        break;
      case Consts.EVT_TREECODSTAT_SELECTED:
      case Consts.EVT_CERCACODSTAT:
      case Consts.EVT_SELCODSTAT:
        if (evt.getNewValue() instanceof CodStat cds)
          m_codStatSel = cds;
        else {
          var newv = evt.getNewValue();
          s_log.warn("EVT_SELCODSTAT: newValue non e' un CodStat ma {}",
              null == newv ? "*null*" : newv.getClass().getSimpleName());
          return;
        }
        Platform.runLater(() -> {
          // DataController data = m_appmain.getData();
          // CodStat cds = data.getCodStatData().decodeCodStat(m_codStatSel);
          //          String szLb = "...";
          //          if (null != cds)
          //            szLb = cds.getDescr();
          btAssignCodStat.setText(m_codStatSel.getCodice());
          lbAssignCodStat.setText(m_codStatSel.getDescr());
          abilitaBottoni();
          btAssignCodStatClick(null);
        });
        break;

      case Consts.EVT_DATASET_CREATED:
        if (evt.getNewValue() instanceof Integer nv) {
          var fmt = NumberFormat.getInstance(Locale.getDefault());
          String szMsg = String.format("Letti %s recs", fmt.format(nv));
          Platform.runLater(() -> lbMsg.setText(szMsg));
        }
        break;

      case Consts.EVT_GUESSDATA_CREATED:
        // System.out.println("EVT_GUESSDATA_CREATED");
        if (evt.getNewValue() instanceof Integer nv) {
          String szMsg = String.format("Letti %s recs", Utils.s_fmtInt.format(nv));
          Platform.runLater(() -> lbMsg.setText(szMsg));
        }
        buildTableView();
        break;

      case Consts.EVT_CLOSE_WIN:
        forceClose();
        break;

      default:
        break;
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
