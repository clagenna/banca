package prova.stat2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import javafx.scene.control.Label;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.stage.Stage;
import sm.clagenna.banca.dati.cds.CodStat;

@ExtendWith(ApplicationExtension.class)
public class ProvaTreeViewCodStatConTestFX {

    @Start
    void start(Stage stage) {
        // Riusa la stessa UI della demo
        new ProvaTreeViewCodStat().start(stage);
    }

    @SuppressWarnings("unchecked")
    private TreeView<CodStat> tree(FxRobot robot) {
        return robot.lookup("#tree").queryAs(TreeView.class);
    }

    @Test
    void laRadiceEMostrataEdEspansa(FxRobot robot) {
        TreeItem<CodStat> root = tree(robot).getRoot();

        assertEquals(CodStat.CSZ_COD_RADICE, root.getValue().getCodice());
        assertTrue(root.isExpanded());
        assertEquals(3, root.getChildren().size());
    }

    @Test
    void clickSuUnNodoAggiornaLEtichettaInfo(FxRobot robot) {
      final String codiceNodo = "06";
        // Cerca la cella che contiene il nodo "02" e ci clicca sopra
        TreeCell<?> cella = (TreeCell<?>) robot.lookup(".tree-cell")
                .match(n -> n instanceof TreeCell<?> c
                        && c.getItem() instanceof CodStat a
                        && codiceNodo.equals(a.getCodice()))
                .query();

        robot.clickOn(cella);

        Label info = robot.lookup("#info").queryAs(Label.class);
        assertTrue(info.getText().startsWith(codiceNodo));
        assertTrue(info.getText().contains("Dare: 0"));
        assertTrue(info.getText().contains("Avere: 0"));
    }

    @Test
    void selezioneProgrammaticaMostraITotaliAggregati(FxRobot robot) {
        TreeView<CodStat> tree = tree(robot);

        // Le modifiche allo stato della UI vanno fatte nel thread JavaFX
        robot.interact(() -> tree.getSelectionModel().select(1)); // nodo "01"

        Label info = robot.lookup("#info").queryAs(Label.class);
        // 01 = 01.1 (1500/400) + 01.2 (800/1200) -> dare 2300, avere 1600
        assertTrue(info.getText().contains("Dare: 2300"));
        assertTrue(info.getText().contains("Avere: 1600"));
    }

    @Test
    void collassareLaRadiceNascondeIFigli(FxRobot robot) {
        TreeView<CodStat> tree = tree(robot);

        robot.interact(() -> tree.getRoot().setExpanded(false));

        assertEquals(1, tree.getExpandedItemCount());
    }
}