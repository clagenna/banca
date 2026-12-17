open module banca {
  exports sm.clagenna.banca.javafx to javafx.graphics;
  exports sm.clagenna.banca.sql;
  exports sm.clagenna.banca.sql.migra;
  exports sm.clagenna.banca.dati;
  exports sm.clagenna.banca.dati.csv;
  exports sm.clagenna.banca.dati.cds;

  
  
  requires java.sql;
  requires transitive java.desktop;
  requires transitive javafx.base;
  requires transitive javafx.fxml;
  requires transitive javafx.web;
  requires transitive javafx.controls;
  requires transitive javafx.graphics;
  
  requires transitive stdc_javafx;
  requires transitive stdc_sql;
  requires transitive stdc_utils;

  requires transitive com.opencsv;

  requires lombok;
  requires org.apache.opennlp.tools;
  requires org.apache.logging.log4j;
  requires java.base;
  // requires org.testfx.junit6;
  // requires jdk.internal.le;
 
}