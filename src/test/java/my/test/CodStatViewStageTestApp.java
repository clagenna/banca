package my.test;

import java.io.IOException;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Mini app di test per aprire solo lo stage di CodStatView.
 *
 * Esecuzione da IDE: Run/Debug As -> Java Application su questa classe.
 */
public class CodStatViewStageTestApp extends Application {

  private static final String FXML = "/sm/clagenna/banca/javafx/CodStatView.fxml";

  @Override
  public void start(Stage stage) throws IOException {
    FXMLLoader loader = new FXMLLoader(CodStatViewStageTestApp.class.getResource(FXML));
    Parent root = loader.load();

    stage.setTitle("CodStatView - stage test");
    stage.setScene(new Scene(root));
    stage.setMinWidth(700);
    stage.setMinHeight(520);
    stage.show();
  }

  public static void main(String[] args) {
    launch(args);
  }
}
