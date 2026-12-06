package prova.stat2;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import javafx.application.Application;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableCell;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableRow;
import javafx.scene.control.TreeTableView;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

public class AtecoTreeViewDemo extends Application {
  private static final NumberFormat FORMATO = NumberFormat.getNumberInstance(Locale.ITALY);

  private CdStat2                              radice;
  private TreeItem<CdStat2>                    treeRoot;
  private TreeTableView<CdStat2>               tree;
  private TreeTableColumn<CdStat2, String>     colCodice;
  private TreeTableColumn<CdStat2, String>     colDescr;
  private TreeTableColumn<CdStat2, BigDecimal> colDare;
  private TreeTableColumn<CdStat2, BigDecimal> colAvere;
  private TreeTableColumn<CdStat2, BigDecimal> colSaldo;
  private Label                                info;

  static {
    FORMATO.setMinimumFractionDigits(2);
    FORMATO.setMaximumFractionDigits(2);
  }

  @Override
  public void start(Stage stage) {
    radice = creaDatiDiProva();

    info = new Label("Seleziona un nodo");
    info.setId("info");
    info.setPadding(new Insets(8));

    treeRoot = costruisciItem(radice);
    TreeTableView<CdStat2> tree = costruisciTreeTableView();

    BorderPane root = new BorderPane(tree);
    root.setBottom(info);

    stage.setTitle("Test TreeTableView ATECO");
    stage.setScene(new Scene(root, 900, 500));
    stage.show();
  }

  private TreeTableView<CdStat2> costruisciTreeTableView() {
    tree = new TreeTableView<>(treeRoot);
    tree.setId("tree");
    tree.setShowRoot(true);
    tree.setColumnResizePolicy(TreeTableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

    colCodice = new TreeTableColumn<>("Codice");
    colCodice.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue().getValue().getCodice()));
    colCodice.setPrefWidth(160);

    colDescr = new TreeTableColumn<>("Descrizione");
    colDescr.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue().getValue().getDescr()));
    colDescr.setPrefWidth(300);

    colDare = colonnaImporto("Dare", CdStat2::getDare, false);
    colAvere = colonnaImporto("Avere", CdStat2::getAvere, false);
    colSaldo = colonnaImporto("Saldo", CdStat2::getSaldo, true);

    tree.getColumns().addAll(List.of(colCodice, //
        colDescr, //
        colDare, //
        colAvere, //
        colSaldo));

    tree.getSelectionModel().selectedItemProperty().addListener((_, _, sel) -> {
      if (sel != null && sel.getValue() != null) {
        CdStat2 n = sel.getValue();
        info.setText("%s | Dare: %s | Avere: %s | Saldo: %s".formatted(n.getCodice(), n.getDare(), n.getAvere(), n.getSaldo()));
      }
    });

    enableDragAndDrop();
    return tree;
  }

  private void enableDragAndDrop() {
    tree.setRowFactory(_ -> {
      TreeTableRow<CdStat2> row = new TreeTableRow<>();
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
        CdStat2 nodoSorgente = radice.find(codiceSorgente);
        CdStat2 nodoDestinazione = row.getItem();

        if (nodoSorgente != null && nodoDestinazione != null && nodoSorgente != nodoDestinazione) {
          radice.spostaNodo(nodoSorgente, nodoDestinazione);
          // Rimuovi il nodo sorgente dal suo padre

          //          if (nodoSorgente.getPadre() != null) {
          //            nodoSorgente.getPadre().getFigli().remove(nodoSorgente);
          //          }
          //
          //          // Aggiungi il nodo sorgente come figlio del nodo destinazione
          //          nodoDestinazione.addFiglio(nodoSorgente);
          //
          //          // Aggiorna i codici e i livelli dei nodi
          //          radice.ricalibraCodice();
          //
          // Ricostruisci l'albero
          treeRoot = costruisciItem(radice);
          tree.setRoot(treeRoot);
          success = true;
        }

        event.setDropCompleted(success);
        event.consume();
      });
      return row;
    });

  }

  /**
   * Colonna numerica allineata a destra; opzionalmente evidenzia i valori
   * negativi.
   */
  private TreeTableColumn<CdStat2, BigDecimal> colonnaImporto(String titolo, Function<CdStat2, BigDecimal> valore,
      boolean evidenziaNegativi) {

    TreeTableColumn<CdStat2, BigDecimal> col = new TreeTableColumn<>(titolo);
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
        String szImp = FORMATO.format(v);
        setText(szImp);
        setAlignment(Pos.CENTER_RIGHT);
        setStyle(evidenziaNegativi && v.signum() < 0 ? "-fx-text-fill: firebrick; -fx-font-weight: bold" : "");
      }
    });
    return col;
  }

  private TreeItem<CdStat2> costruisciItem(CdStat2 nodo) {
    TreeItem<CdStat2> item = new TreeItem<>(nodo);
    item.setExpanded(true);
    nodo.getFigli().forEach(f -> item.getChildren().add(costruisciItem(f)));
    return item;
  }

  private CdStat2 creaDatiDiProva() {
    radice = new CdStat2();
    radice.addNodo("nonno 6", 6);
    radice.addNodo("padre 6.1", 6, 1);
    radice.addNodo("Figlio 6.1.1", 6, 1, 1);
    radice.addNodo("Padre 6.2", 6, 2);
    radice.addNodo("Figlio 6.2.1", "6.2.1");
    radice.addNodo("Figlio 6.2.2", 6, 2, 2);
    radice.addNodo("padre 6.4", 6, 4);
    radice.addNodo("nonno 7", 7);
    radice.addNodo("padre 7.1", 7, 1);
    radice.addNodo("padre 7.2", 7, 2);
    radice.addNodo("figlio 7.2.1", 7, 2, 1);
    radice.addNodo("figlio 10.13.07", "10.13.7");
    radice.addNodo("figlio 10.13.08.03", 10, 13, 8, 3);
    radice.addNodo("figlio 10.13.08.04", 10, 13, 8, 4);

    // aggiungo valori di dare e avere per testare la visualizzazione
    radice.find("6.1.1").addAvere(5.17);
    radice.find("6.2.2").addAvere(10.19);
    radice.find("6.2.2").addDare(20.);
    radice.find("6.4").addDare(23.);
    radice.find("7.2.1").addAvere(30.37);
    radice.find("10.13.08.03").addDare(40.);
    radice.find("10.13.08.04").addAvere(50.50);
    return radice;
  }

  public static void main(String[] args) {
    Application.launch(AtecoTreeViewDemo.class, args);
  }

}
