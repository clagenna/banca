package sm.clagenna.banca.javafx;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.value.ObservableValue;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableCell;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableRow;
import javafx.scene.control.TreeTableView;
import javafx.scene.control.cell.TreeItemPropertyValueFactory;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.TransferMode;
import javafx.stage.Modality;
import javafx.stage.Stage;
import lombok.Getter;
import lombok.Setter;
import sm.clagenna.banca.dati.Consts;
import sm.clagenna.banca.dati.DataModel;
import sm.clagenna.banca.dati.cds.CodStat;
import sm.clagenna.banca.sql.SqlGest;
import sm.clagenna.stdcla.javafx.IStartApp;
import sm.clagenna.stdcla.javafx.JFXUtils;
import sm.clagenna.stdcla.javafx.MessageDialog;
import sm.clagenna.stdcla.utils.AppProperties;
import sm.clagenna.stdcla.utils.ParseData;
import sm.clagenna.stdcla.utils.Utils;
import sm.clagenna.stdcla.utils.sys.ex.DatasetException;

public class CodStatView implements Initializable, IStartApp, PropertyChangeListener {
  private static final Logger s_log        = LogManager.getLogger(CodStatView.class);
  public static final String  CSZ_FXMLNAME = "CodStatView.fxml";

  @FXML
  private Button                               btCercaFile;
  @FXML
  private CheckBox                             ckFiltra;
  @FXML
  private Button                               btImportFile;
  @FXML
  private TextField                            txDescr;
  @FXML
  private TextField                            txFileCodStat;
  @FXML
  private TreeTableView<CodStat>               treeview;
  @FXML
  private TreeTableColumn<CodStat, String>     colCodStat;
  @FXML
  private TreeTableColumn<CodStat, String>     colDescr;
  @FXML
  private TreeTableColumn<CodStat, Integer>    colQtaMovs;
  @FXML
  private TreeTableColumn<CodStat, BigDecimal> colTotAvere;
  @FXML
  private TreeTableColumn<CodStat, BigDecimal> colTotDare;
  @FXML
  private TreeTableColumn<CodStat, BigDecimal> colSaldo;

  // menu contestuale del tree view
  private MenuItem mnuFiltraMovimenti;
  private MenuItem mnuModifica;
  private MenuItem mnuAggiungi;
  private MenuItem mnuElimina;

  private AppProperties     props;
  private DataModel         model;
  private CodStat           radiceCds;
  private TreeItem<CodStat> codStatData;
  @Getter @Setter
  private Path              importFile;
  private String            styMatchDescr;

  @Getter @Setter
  private Scene          myScene;
  private Stage          lstage;
  private CodStatModView modTreeView;
  private CodStat        lastSelCodStat;
  private Stage          stageModCodStat;
  private AtomicBoolean  semaSelectCds;

  public CodStatView() {
    styMatchDescr = "gold";
  }

  @Override
  public void initialize(URL location, ResourceBundle resources) {
    s_log.debug("CodStatView.initialize() - location:{} resources:{}", location, resources);

  }

  @Override
  public void initApp(AppProperties p_props) {
    model = DataModel.getInst();
    props = model.getProps();
    model.addPropertyChangeListener(this);
    semaSelectCds = new AtomicBoolean(false);
    s_log.debug("CodStatView.initApp() - props:{}", model.getPropsFile());
    radiceCds = model.getRadiceCds();
    costruisciTreeView();
    impostaLaForm();
    impostaMenuContestuale();
    txDescr.textProperty().addListener((obj, old, nv) -> txDescrSel(obj, old, nv));
  }

  private void impostaMenuContestuale() {

    mnuFiltraMovimenti = new MenuItem("Filtra Movimenti");
    mnuFiltraMovimenti.setOnAction((ActionEvent _) -> {
      treeView_filtra(null);
    });

    mnuModifica = new MenuItem("Modifica");
    mnuModifica.setOnAction((ActionEvent _) -> {
      TreeItem<CodStat> curr = treeview.getSelectionModel().getSelectedItem();
      treeView_modTree(true, curr != null ? curr.getValue() : null);
    });

    mnuAggiungi = new MenuItem("Aggiungi");
    mnuAggiungi.setOnAction((ActionEvent _) -> {
      TreeItem<CodStat> curr = treeview.getSelectionModel().getSelectedItem();
      treeView_modTree(false, null != curr ? curr.getValue() : null);
    });

    mnuElimina = new MenuItem("Elimina");
    mnuElimina.setOnAction((ActionEvent _) -> {
      if (treeview.getSelectionModel().getSelectedItems().size() > 1)
        treeView_eliminaCodstatMulti();
      else
        treeView_eliminaCodstat();
    });

    SeparatorMenuItem sp1 = new SeparatorMenuItem();

    MenuItem mi5 = new MenuItem("Esporta CSV");
    mi5.setOnAction((ActionEvent _) -> {
      treeView_esportaCSV();
    });

    ContextMenu menu = new ContextMenu();
    menu.getItems().addAll(mnuFiltraMovimenti, mnuModifica, mnuAggiungi, mnuElimina, sp1, mi5);
    // liBanca.setContextMenu(menu);
    treeview.setContextMenu(menu);

  }

  private void impostaLaForm() {
    lstage = null;
    if (myScene == null)
      myScene = treeview.getScene();
    if (lstage == null && myScene != null)
      lstage = (Stage) myScene.getWindow();
    if (lstage == null) {
      s_log.error("Non trovo lo stage per CodStatView");
      return;
    }
    JFXUtils.readPosStage(lstage, props, Consts.PROP_POSview_codstatView);
    changeSkin();
    txFileCodStat.focusedProperty().addListener((_, _, nw) -> {
      if ( !nw) {
        String szFiCds = txFileCodStat.getText();
        if (null == szFiCds || szFiCds.length() < 4)
          return;
        Path pth = Paths.get(szFiCds);
        settaImportFile(pth, false);
        return;
      }
    });
    btImportFile.setDisable(true);
    if (lstage != null)
      lstage.setOnCloseRequest(_ -> {
        closeApp(props);
      });
    getMyScene().setOnKeyPressed(e -> premutoTasto(e));
    getMyScene().setOnKeyReleased(e -> rilascioTasto(e));
  }

  private void costruisciTreeView() {
    // System.out.println("CodStatView.costruisciTreeView()");
    creaColsTreeView(props);
    enableDragAndDrop();
    // lo ha gia fatto il model.initApp(props);
    // codStatData = model.costruisciTreeItem(radiceCds);
    codStatData = model.getCodStatData();
    treeview.setRoot(codStatData);
    creaSelectionEvent();
  }

  private void refreshTreeCodstat() {
    refreshTreeCodstat(null);
  }

  private void refreshTreeCodstat(CodStat cds) {
    codStatData = model.costruisciTreeItem(radiceCds);
    treeview.setRoot(codStatData);
    expandTreeItem(cds);
    //    if (null != cds) {
    //      TreeItem<CodStat> tsel = findTreeItem(codStatData, cds);
    //      if (null != tsel) {
    //        expandParents(tsel);
    //        treeview.getSelectionModel().select(tsel); ??
    //        treeview.scrollTo(treeview.getRow(tsel));
    //      }
    //    }
    treeview.refresh();
  }

  //  private TreeItem<CodStat> findTreeItem(TreeItem<CodStat> root, CodStat codice) {
  //    if (null == root || null == codice)
  //      return null;
  //    if (codice.equals(root.getValue()))
  //      return root;
  //    for (TreeItem<CodStat> child : root.getChildren()) {
  //      TreeItem<CodStat> found = findTreeItem(child, codice);
  //      if (found != null)
  //        return found;
  //    }
  //    return null;
  //  }
  //
  //  private void expandParents(TreeItem<CodStat> tnod) {
  //    if (null == tnod)
  //      return;
  //    expandParents(tnod.getParent());
  //    tnod.setExpanded(true);
  //  }

  private void creaSelectionEvent() {
    // Listener per selezione nodo e diffusione del codice Stat selezionato
    treeview.getSelectionModel().selectedItemProperty().addListener((_, _, nv) -> {
      // se non riesco a prendere il semaforo allora esco subito, altrimenti entro e lo tengo fino alla fine del metodo
      // System.out.printf("selectionEvent(%s)\n", semaSelectCds.get());
      if ( !semaSelectCds.compareAndSet(false, true)) {
        return;
      }
      try {
        if (null != nv && nv.getValue().getNodNum() > 0) { // scarto la radice che ha nodNum=0
          lastSelCodStat = nv.getValue();
          String sel = lastSelCodStat.getCodice();
          model.setCodStat(sel);
          Platform.runLater(() -> {
            model.firePropertyChange(Consts.EVT_TREECODSTAT_SELECTED, null, lastSelCodStat);
          });
          if (ckFiltra.isSelected()) {
            Platform.runLater(() -> {
              treeView_filtra((Object) null);
            });
          }
        }
      } finally {
        semaSelectCds.set(false);
        // System.out.printf("selectionEvent(%s)\n", semaSelectCds.get());
      }
    });

  }

  private void creaColsTreeView(AppProperties p_props) {
    colCodStat.setCellValueFactory(new TreeItemPropertyValueFactory<>("codice"));
    double vv = p_props.getDoubleProperty(Consts.PROP_CDST_DIM_COL1);
    if (vv > 0)
      colCodStat.setPrefWidth(vv);

    colDescr.setCellValueFactory(new TreeItemPropertyValueFactory<>("descr"));
    vv = p_props.getDoubleProperty(Consts.PROP_CDST_DIM_COL2);
    if (vv > 0)
      colDescr.setPrefWidth(vv);

    colonnaIntero(colQtaMovs, CodStat::getQtaMovs);
    vv = p_props.getDoubleProperty(Consts.PROP_CDST_DIM_QTAMOVS);
    if (vv > 0)
      colQtaMovs.setPrefWidth(vv);

    colonnaImporto(colTotDare, CodStat::getDare, false);
    vv = p_props.getDoubleProperty(Consts.PROP_CDST_DIM_DARE);
    if (vv > 0)
      colTotDare.setPrefWidth(vv);

    colonnaImporto(colTotAvere, CodStat::getAvere, false);
    vv = p_props.getDoubleProperty(Consts.PROP_CDST_DIM_AVERE);
    if (vv > 0)
      colTotAvere.setPrefWidth(vv);

    colonnaImporto(colSaldo, CodStat::getSaldo, true);
    vv = p_props.getDoubleProperty(Consts.PROP_CDST_DIM_SALDO);
    if (vv > 0)
      colSaldo.setPrefWidth(vv);
  }

  /**
   * Colonna numerica allineata a destra; opzionalmente evidenzia i valori
   * negativi.
   */
  private TreeTableColumn<CodStat, BigDecimal> colonnaImporto(TreeTableColumn<CodStat, BigDecimal> col,
      Function<CodStat, BigDecimal> valore, boolean evidenziaNegativi) {
    col.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(valore.apply(cd.getValue().getValue())));
    col.setPrefWidth(110);
    col.setCellFactory(_ -> new TreeTableCell<>() {
      @Override
      protected void updateItem(BigDecimal v, boolean empty) {
        super.updateItem(v, empty);
        if (empty || v == null) {
          setText(null);
          setStyle("");
          return;
        }
        if (v.signum() == 0) {
          setText("");
          setStyle("");
          return;
        }
        String szImp = Utils.formatImporto(v);
        setText(szImp);
        setAlignment(Pos.CENTER_RIGHT);
        if (evidenziaNegativi)
          setStyle(evidenziaNegativi && v.signum() < 0 ? "-fx-text-fill: firebrick; -fx-font-weight: bold"
              : "-fx-text-fill: darkgreen; -fx-font-weight: bold");
      }
    });
    return col;
  }

  /**
   * Colonna numerica allineata a destra; opzionalmente evidenzia i valori
   * negativi.
   */
  private TreeTableColumn<CodStat, Integer> colonnaIntero(TreeTableColumn<CodStat, Integer> col,
      Function<CodStat, Integer> valore) {
    col.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(valore.apply(cd.getValue().getValue())));
    col.setPrefWidth(80);
    col.setCellFactory(_ -> new TreeTableCell<>() {
      @Override
      protected void updateItem(Integer v, boolean empty) {
        super.updateItem(v, empty);
        if (empty || v == null) {
          setText(null);
          setStyle("");
          return;
        }
        if (v == 0) {
          setText("");
          setStyle("");
          return;
        }
        String szIval = Utils.formatInteger(v);
        setText(szIval);
        setAlignment(Pos.CENTER_RIGHT);
      }
    });
    return col;
  }

  private void enableDragAndDrop() {
    treeview.setRowFactory(_ -> {
      TreeTableRow<CodStat> row = new TreeTableRow<>() {

        // UPDATE ITEM EVENT: evidenzia la riga se il nodo è stato trovato dalla ricerca
        @Override
        protected void updateItem(CodStat item, boolean empty) {
          if (null == item || empty) {
            setStyle("");
            super.updateItem(item, empty);
            return;
          }
          if (item.isMatched()) {
            if ( !isSelected())
              setStyle("-fx-background-color:" + styMatchDescr + ";");
          } else
            setStyle("");
          super.updateItem(item, empty);
        }
      };

      // -------------------------------------------------------------
      //  START DRAG AND DROP
      row.setOnDragDetected(event -> {
        if ( !row.isEmpty()) {
          Dragboard db = row.startDragAndDrop(TransferMode.MOVE);
          ClipboardContent content = new ClipboardContent();
          content.putString(row.getItem().getCodice());
          db.setContent(content);
          event.consume();
        }
      });

      // -------------------------------------------------------------
      //  DRAG OVER
      row.setOnDragOver(event -> {
        Dragboard db = event.getDragboard();
        if (event.getGestureSource() != row && db.hasString()) {
          event.acceptTransferModes(TransferMode.MOVE);
        }
        event.consume();
      });

      // -------------------------------------------------------------
      //  DROP
      row.setOnDragDropped(event -> {
        Dragboard db = event.getDragboard();
        boolean success = false;
        if ( !db.hasString()) {
          event.setDropCompleted(success);
          // event.consume();
          return;
        }
        String codiceSorgente = db.getString();
        CodStat nodoSorgente = radiceCds.find(codiceSorgente);
        CodStat nodoDestinazione = row.getItem();

        if (nodoSorgente != null && nodoDestinazione != null && nodoSorgente != nodoDestinazione) {
          radiceCds.spostaNodo(nodoSorgente, nodoDestinazione);
          // Ricostruisci l'albero
          refreshTreeCodstat();
          success = true;
        }

        event.setDropCompleted(success);
        event.consume();
      });
      return row;
    });
  }

  @FXML
  void btCercaFileClick(ActionEvent event) {
    System.out.println("CodStatView.btCercaFileClick()");
  }

  @FXML
  void btImportFileClick(ActionEvent event) {
    System.out.println("CodStatView.btImportFileClick()");
  }

  @FXML
  void onEnterFileCodStat(ActionEvent event) {
    System.out.println("CodStatView.onEnterFileCodStat()");
  }

  @FXML
  Object premutoTasto(KeyEvent p_e) {
    // System.out.println("CodStatView.premutoTasto()");
    // System.out.printf("CodstatView.premutoTasto(%s, cc=%s)=%s\n", p_e.getCode().toString(), p_e.getCharacter(), p_e.toString());
    KeyCode key = p_e.getCode();
    switch (key) {
      case ENTER:
        break;
      case F5:
        // btCercaFileClick(null);
        // refreshTreeCodstat()
        break;
      case CONTROL:
      case SHIFT:
        treeview.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        enableMenuContestuale(false);
        break;
      case QUOTE:
        if (p_e.isShiftDown()) {
          String szPrologo = "Hai premuto 'Quote', Guida agli shortcuts";
          JFXUtils.showHelpPopup(lstage, szPrologo, Consts.main_shortcuts, "Guida agli shortcuts");
        }
        break;
      default:
        break;
    }
    return null;

  }

  @FXML
  Object rilascioTasto(KeyEvent p_e) {
    // System.out.printf("CodstatView.rilascioTasto(%s)\n", p_e.getCode().toString());
    KeyCode key = p_e.getCode();
    switch (key) {
      case ENTER:
      case F5:
        refreshTreeCodstat();
        break;
      case CONTROL:
      case SHIFT:
        treeview.getSelectionModel().setSelectionMode(javafx.scene.control.SelectionMode.SINGLE);
        enableMenuContestuale(true);
        break;
      default:
        break;
    }
    return null;
  }

  /**
   * Se scrivo un pezzo di testo nel text box della descrizione di CodStat
   * ({@link #txDescr} allora evidenzio ed espando tutti quei nodi che hanno
   * quel pezzo di testo
   *
   * @param obj
   * @param old
   * @param nv
   * @return
   */
  private Object txDescrSel(ObservableValue<? extends String> obj, String old, String nv) {
    if ( !Utils.isValue(nv) || nv.length() <= 2)
      return null;
    // System.out.printf("CodStatView.txDescrSel(\"%s\")\n", nv);
    radiceCds.clearMatched();
    radiceCds.searchMatched(nv);
    treeview.refresh(); // !! validato !!
    Platform.runLater(() -> expandMatched(codStatData));
    return null;
  }

  private void expandMatched(TreeItem<CodStat> tnod) {
    if (null == tnod)
      return;
    CodStat cds = tnod.getValue();
    // 1) cerco il nodo marchiato da espandere
    if (cds.isMatched()) {
      tnod.setExpanded(true);
      // 2) espando anche i genitori del nodo trovato, altrimenti non si vede nulla
      TreeItem<CodStat> retroExpand = tnod.getParent();
      while (retroExpand != null) {
        retroExpand.setExpanded(true);
        retroExpand = retroExpand.getParent();
      }
    }
    // 3) ricorsivamente cerco tra i figli del nodo corrente se ci sono altri nodi marchiati da espandere
    tnod.getChildren().forEach(ti -> expandMatched(ti));
  }

  private void settaImportFile(Path path, boolean bSetTx) {
    String szMsg = String.format("CodStatView: setta Import File = %s", null != path ? path.toString() : "*null*");
    // System.out.println(szMsg);
    s_log.debug(szMsg);
    setImportFile(path);
    if (bSetTx)
      txFileCodStat.setText(path.toString());
    btImportFile.setDisable( !Files.exists(path, LinkOption.NOFOLLOW_LINKS));
  }

  private void enableMenuContestuale(boolean bEna) {
    mnuFiltraMovimenti.setDisable( !bEna);
    mnuModifica.setDisable( !bEna);
    mnuAggiungi.setDisable( !bEna);
  }

  /**
   * Filtra i movimenti in base al codice Stat selezionato dal menu contestuale
   * dell'albero dei codici statistici MenuItem("Filtra Movimenti");<br/>
   * Oppure se e' check-ato il check box {@link #ckFiltra} allora filtra i
   * movimenti in base al click su ogni codice Stat selezionato nell'albero dei
   * codici statistici.
   *
   * @param value
   */
  private void treeView_filtra(Object value) {
    lastSelCodStat = treeview.getSelectionModel().getSelectedItem().getValue();
    System.out.printf("treeView_filtra(%s)\n", semaSelectCds.get());
    if ( !semaSelectCds.compareAndSet(false, true)) {
      return;
    }
    if (null != lastSelCodStat) {
      String szMsg = String.format("CodStatView.treeView_filtra emiss. evento %s (\"%s\")", Consts.EVT_FILTER_CODSTAT,
          lastSelCodStat.getCodice());
      s_log.debug(szMsg);
      model.firePropertyChange(Consts.EVT_FILTER_CODSTAT, null, lastSelCodStat);
      Platform.runLater(() -> {
        expandTreeItem(lastSelCodStat.getCodice());
        semaSelectCds.set(false);
        System.out.printf("treeView_filtra(%s)\n", semaSelectCds.get());
      });
    }
  }

  private void expandTreeItem(String cds) {
    if (null == cds || cds.length() < 2)
      return;
    TreeItem<CodStat> tri = model.findTreeItem(codStatData, cds);
    expandTreeItem(tri);
  }

  private void expandTreeItem(CodStat cds) {
    if (cds == null)
      return;
    TreeItem<CodStat> tri = model.findTreeItem(codStatData, cds.getCodice());
    expandTreeItem(tri);
  }

  private void expandTreeItem(TreeItem<CodStat> tri) {
    if (null == tri)
      return;
    tri.setExpanded(true);
    treeview.scrollTo(treeview.getRow(tri));
    try {
      System.out.printf("expandTreeItem(%s)\n", semaSelectCds.get());
      semaSelectCds.set(true);
      treeview.getSelectionModel().select(tri);
      System.out.printf("CodStatView.expandTreeItem()\n", tri.getValue().getCodice());

      TreeItem<CodStat> parent = tri.getParent();
      while (null != parent) {
        parent.setExpanded(true);
        parent = parent.getParent();
      }
    } finally {
      semaSelectCds.set(false);
      System.out.printf("expandTreeItem(%s)\n", semaSelectCds.get());
    }
    // System.out.printf("CodStatView.expandTreeItem(%s)\n", tri.getValue().getCodice());
  }

  /**
   * Apre la finestra di modifica del codice Stat selezionato dal menu
   * contestuale dell'albero dei codici statistici MenuItem("modifica");
   *
   * @param bModif
   *          se true modifica, se false aggiunge un figlio al codice
   *          selezionato
   */
  private void treeView_modTree(boolean bModif, CodStat cds) {
    if (null == cds /* || !cds.isValid() */) {
      MessageDialog.messageDialog(AlertType.WARNING, "Non ho un codice Stat valido da modificare");
      return;
    }
    URL url = getClass().getResource(CodStatModView.CSZ_FXMLNAME);
    if (url == null)
      url = getClass().getClassLoader().getResource(CodStatModView.CSZ_FXMLNAME);
    Parent radice;
    modTreeView = null;
    try {
      FXMLLoader fxmlLoad = new FXMLLoader(url);
      //      radice = FXMLLoader.load(url);
      radice = fxmlLoad.load();
      modTreeView = fxmlLoad.getController();
    } catch (IOException e) {
      s_log.error("Errore caricamento FXML {}", CodStatModView.CSZ_FXMLNAME, e);
      return;
    }

    stageModCodStat = new Stage();
    Scene scene = new Scene(radice, 444, 211);
    stageModCodStat.setScene(scene);
    stageModCodStat.initOwner(lstage);
    stageModCodStat.initModality(Modality.APPLICATION_MODAL);
    stageModCodStat.setTitle("Modifica dei Codici Statistici");
    stageModCodStat.setX(20.);
    stageModCodStat.setY(20.);
    JFXUtils.readPosStage(stageModCodStat, props, Consts.PROP_POSVIEW_modcodstat);
    // assumo che il codice Stat selezionato sia valido, altrimenti non avrei potuto aprire la finestra di modifica
    // TreeItem<CodStat> ticds = treeview.getSelectionModel().getSelectedItem();
    //    if (null == cds && null != ticds)
    //      cds = ticds.getValue();
    CodStat cdsLavoro = null != cds ? (CodStat) cds.clone() : null;
    if (modTreeView != null) {
      modTreeView.setMyScene(scene);
      if (bModif) {
        // vado in modifica dello stesso codice Stat, passo la copia di lavoro
        modTreeView.setCdsLavoro(cdsLavoro);
        modTreeView.setModeModifica(true);
      } else {
        // vado in inserimento di un nuovo codice Stat, passo una copia di lavoro
        cdsLavoro = cdsLavoro.findFirstFreeCode();
        // cdsLavoro = model.getCodStatData().findFirstFreeCode(cdsLavoro);
        // cdsLavoro.setIdCodStat(0);
        // cdsLavoro.setDescr("");
        modTreeView.setCdsLavoro(cdsLavoro);
      }
      modTreeView.initApp(props);
    }
    stageModCodStat.show();
  }

  /**
   * Elimina il codice Stat selezionato dal menu contestuale dell'albero dei
   * codici statistici MenuItem("Elimina");
   */
  private void treeView_eliminaCodstat() {
    // MessageDialog.messageDialog(AlertType.WARNING, "Cancella Cod. Stat. ancora da implementare");
    TreeItem<CodStat> tricds = treeview.getSelectionModel().getSelectedItem();
    if (null == tricds || null == tricds.getValue()) {
      MessageDialog.messageDialog(AlertType.WARNING, "Non ho un codice Stat valido da eliminare");
      return;
    }
    CodStat cds2Del = tricds.getValue();
    List<CodStat> liDel = cds2Del.getPossibleDelete();
    SqlGest sqlg = (SqlGest) model.getSqlgest();
    int qtaMovs = sqlg.getQtaIdCodstatsInMov(liDel);
    String szMsg = String.format("Sei sicuro di voler eliminare il codice Stat.:<br/>" //
        + "<b> %s</b><br/> e tutti i suoi %d figli per un totale di %d movimenti ?", //
        cds2Del.toString(), cds2Del.getSize() - 1, qtaMovs);
    Optional<ButtonType> btRet = MessageDialog.messageDialog(AlertType.CONFIRMATION, szMsg, ButtonType.YES);
    if (btRet.isEmpty() || btRet.get().equals(ButtonType.NO))
      return;
    s_log.info("Da CodStatView eliminare Codstat {}", cds2Del.toString());
    radiceCds.delete(cds2Del);
    liDel = radiceCds.getLiDeleted();
    if (qtaMovs > 0) {
      s_log.debug("Azzero {} codici Statistici dai movimenti nel DB", qtaMovs);
      int nNullated = sqlg.azzeraIdCodStats(liDel);
      s_log.info("Azzerati {} codici Statistici dai movimenti nel DB", nNullated);
    }
    if (null != liDel && liDel.size() > 0) {
      s_log.debug("Elimino {} codici Statistici dal DB", liDel.size());
      liDel.stream().forEach(c -> {
        String szm = eliminaDalDB(cds2Del);
        s_log.debug("Eliminazione CodStat {}, msg={}", c.toString(), szm);
        model.firePropertyChange(Consts.EVT_TREECODSTAT_CHANGED, null, cds2Del);
      });
      radiceCds.clearDeleted();
    }
    szMsg = String.format("Eliminato il codice Stat.:<br/><b> %s</b>", cds2Del.toString());
    MessageDialog.messageDialog(AlertType.INFORMATION, szMsg);
  }

  // FIXME verifica la foreign key, se ci sono movimenti collegati non elimina il codice Stat
  private String eliminaDalDB(CodStat cds2Del) {
    String szMsg;
    SqlGest sqlg = (SqlGest) model.getSqlgest();
    szMsg = sqlg.deleteCodStat(cds2Del);
    model.firePropertyChange(Consts.EVT_TREECODSTAT_CHANGED, null, cds2Del);
    return szMsg;
  }

  /** Elimina piu cod stat dal tree */
  private void treeView_eliminaCodstatMulti() {
    ObservableList<TreeItem<CodStat>> sels = treeview.getSelectionModel().getSelectedItems();
    String allStats = sels.stream().map(s -> s.getValue().toString()).reduce((a, b) -> a + "<br/>" + b).orElse("");
    String szMsg = String.format("Sei sicuro di voler eliminare i codici Stat.:<br/><b> %s</b>", allStats);
    Optional<ButtonType> btRet = MessageDialog.messageDialog(AlertType.CONFIRMATION, szMsg, ButtonType.YES);
    if (btRet.isEmpty() || btRet.get().equals(ButtonType.NO))
      return;
    s_log.debug("Da CodStatView elimina Codstat multipli: {}", allStats.replace("<br/>", ", "));

    for (TreeItem<CodStat> mcds : sels) {
      CodStat cds2del = mcds.getValue();
      // String msg = sqlg.deleteCodStat(cds2del);
      String msg = eliminaDalDB(cds2del);
      s_log.debug("Eliminazione CodStat {}, msg={}", cds2del.toString(), msg);
      model.firePropertyChange(Consts.EVT_TREECODSTAT_CHANGED, null, cds2del);
    }
    radiceCds.clearDeleted();
    szMsg = String.format("Eliminati i codici Stat.:<br/><b> %s</b>", allStats);
    MessageDialog.messageDialog(AlertType.INFORMATION, szMsg);
  }

  private void treeView_esportaCSV() {
    CodStat radiceCds = model.getRadiceCds();
    String szNow = ParseData.formatDate(LocalDateTime.now()).replace(' ', '_').replace(':', '-');
    szNow = szNow.length() > 19 ? szNow.substring(0, 19) : szNow;
    String szCsvFile = String.format("CodStat_Estratto_%s.csv", szNow);
    String szMsg = String.format("Export di CodStat di %d elems, sul file: %s", radiceCds.getSize(), szCsvFile);
    try {
      radiceCds.exportToCsv(szCsvFile);
      s_log.info(szMsg);
      MessageDialog.messageDialog(AlertType.INFORMATION, szMsg);
    } catch (DatasetException e) {
      szMsg = String.format("Errore export di CodStat di %d elems, sul file: %s, err=%s", radiceCds.getSize(), szCsvFile,
          e.getMessage());
      s_log.error(szMsg);
      MessageDialog.messageDialog(AlertType.ERROR, szMsg);
    }
  }

  @Override
  public void propertyChange(PropertyChangeEvent evt) {
    String szEvtId = evt.getPropertyName();
    // System.out.printf("CodStatView.propertyChange(\"%s\")\n", szEvtId);
    Object obj = evt.getNewValue();
    switch (szEvtId) {

      case Consts.EVT_CHANGESKIN:
        changeSkin();
        break;

      case Consts.EVT_TREECODSTAT_CHANGED:
        if (obj instanceof CodStat cds) {
          CodStat sel = lastSelCodStat != null ? lastSelCodStat : cds;
          s_log.debug("CodStatView.propertyChange() - EVT_TREECODSTAT_CHANGED, cds={}", null != sel ? sel.toString() : "*null*");
          refreshTreeCodstat(sel);
          // questo lo fa gia la refreshTreeCodstat(cds) che ricostruisce l'albero e seleziona il nodo cds
          //          if (null != lastSelCodStat) {
          //            TreeItem<CodStat> tsel = findTreeItem(codStatData, lastSelCodStat);
          //            if (null != tsel) {
          //              expandParents(tsel);
          //              treeview.getSelectionModel().select(tsel);
          //              treeview.scrollTo(treeview.getRow(tsel));
          //            }
          //          }
        }
        break;

      case Consts.EVT_CLOSE_WIN:
        forceClose();
        break;

      default:
        break;
    }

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
  public void closeApp(AppProperties p_p) {
    if (null == props)
      return;
    model.removePropertyChangeListener(this);
    radiceCds = null;
    codStatData = null;
    if (myScene == null) {
      s_log.error("Il campo Scene risulta = **null**");
      return;
    }
    JFXUtils.savePosStage(lstage, props, Consts.PROP_POSview_codstatView);
    double vv = colCodStat.getWidth();
    props.setProperty(Consts.PROP_CDST_DIM_COL1, Integer.valueOf((int) vv));
    vv = colDescr.getWidth();
    props.setProperty(Consts.PROP_CDST_DIM_COL2, Integer.valueOf((int) vv));
    vv = colQtaMovs.getWidth();
    props.setProperty(Consts.PROP_CDST_DIM_QTAMOVS, Integer.valueOf((int) vv));
    vv = colTotDare.getWidth();
    props.setProperty(Consts.PROP_CDST_DIM_DARE, Integer.valueOf((int) vv));
    vv = colTotAvere.getWidth();
    props.setProperty(Consts.PROP_CDST_DIM_AVERE, Integer.valueOf((int) vv));
    vv = colSaldo.getWidth();
    props.setProperty(Consts.PROP_CDST_DIM_SALDO, Integer.valueOf((int) vv));
    props = null;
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
