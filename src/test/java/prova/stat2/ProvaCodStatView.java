package prova.stat2;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import sm.clagenna.banca.dati.DataModel;
import sm.clagenna.stdcla.javafx.MessageDialog;
import sm.clagenna.stdcla.utils.AppProperties;

public class ProvaCodStatView extends Application {
  private static final Logger s_log                   = LogManager.getLogger(ProvaCodStatView.class);
  private static final String CSZ_PROVA_CDSVIEW_PROPS = "dati/ProvaCodStatView.properties";

  private Stage         primaryStage;
  private Scene         scene;
  private DataModel     model;
  private CodStatView   controller;

  public ProvaCodStatView() {
    //
  }

  @Override
  public void start(Stage stage) throws Exception {
    primaryStage = stage;
    AppProperties.setSingleton(false);
    MessageDialog.setStage(primaryStage);
    openModel();

    primaryStage.setTitle("Prova visualizzazione Codici Statistici");
    scene = buildFormCodStatView();
    primaryStage.setScene(scene);
    primaryStage.setOnShown(_ -> controller.initApp(null));
    // primaryStage.setOnHiding(_ -> controller.closeApp(null));
    primaryStage.show();
  }

  private void openModel() {
    model = new DataModel();
    model.setPropsFile(CSZ_PROVA_CDSVIEW_PROPS);
    model.initApp(null);
    s_log.info("Java Version:{}", System.getProperty("java.runtime.version"));
    s_log.info("JavaFX Version:{}", System.getProperty("javafx.runtime.version"));
  }

  private Scene buildFormCodStatView() {
    System.out.println("ProvaCdStat2View.buildFormCodStatView()");
    FXMLLoader loader = new FXMLLoader(getClass().getResource( CodStatView.CSZ_FXMLNAME));
    Parent root = null;
    try {
      root = loader.load();
      controller = loader.getController();
    } catch (Exception e) {
      s_log.error("Errore caricamento FXML: " + CodStatView.CSZ_FXMLNAME, e);
      System.exit( -1);
    }
    scene = new Scene(root);
    primaryStage.setScene(scene);
    primaryStage.setMinWidth(700);
    primaryStage.setMinHeight(520);
    return scene;
  }

  @Override
  public void stop() {
    if (model != null) {
      AppProperties props = model.getProps();
      model.closeApp(props);
      model = null;
      props.salvaSuProperties();
    }
  }

  public static void main(String[] args) {
    AppProperties.setSingleton(false);
    Application.launch(ProvaCodStatView.class, args);
  }

}
