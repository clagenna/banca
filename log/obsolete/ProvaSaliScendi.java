package prova.stat2;

import org.junit.jupiter.api.Test;

import sm.clagenna.banca.dati.DataModel;
import sm.clagenna.banca.dati.cds.CodStat;
import sm.clagenna.banca.dati.cds.TreeCodStat;
import sm.clagenna.stdcla.utils.AppProperties;

public class ProvaSaliScendi {

  private TreeCodStat tree;
  private DataModel   model;

  @Test
  public void doTheJob() {
    AppProperties.setSingleton(false);
    model = new DataModel();
    model.initApp(null);
    tree = new TreeCodStat();
    aggiungi(6, 0, 0, "nonno 6 primo");
    aggiungi(6, 1, 0, "padre 6.1 primo");
    aggiungi(6, 2, 0, "Padre 6.2 secondo");
    aggiungi(7, 0, 0, "nonno 7 primo");
    aggiungi(7, 1, 0, "padre 7.1 primo");
    aggiungi(7, 2, 0, "padre 7.2 primo");
    aggiungi(7, 2, 1, "figlio 7.2.1 primo");

    caso1Sali0();

//    aggiungi(1, 2, 0, "padre 1->2 primo");
//    aggiungi(1, 0, 0, "nonno 1 primo");
//    aggiungi(2, 0, 0, "nonno 2 primo");
  }

  private void caso1Sali0() {
    CodStat siMuove = tree.find("6.1");
    System.out.printf("\n---------- Sali 0 %s -----------\n", siMuove.getCodice());
    StringBuilder sb = new StringBuilder();
    sb = tree.printAll(sb);
    System.out.println(sb.toString());
    CodStat versoChi = tree.find("7");
    siMuove.setFather(versoChi);
    System.out.printf("---------- Salito! 0 %s -----------\n", siMuove.getCodice());
    sb = new StringBuilder();
    sb = tree.printAll(sb);
    System.out.println(sb.toString());

  }

  private void aggiungi(int i, int j, int k, String descr) {
    String szCod = null;
    if (k > 0)
      szCod = String.format("%02d.%02d.%02d", i, j, k);
    else if (j > 0)
      szCod = String.format("%02d.%02d", i, j);
    else if (i > 0)
      szCod = String.format("%02d", i);
    CodStat cds = new CodStat();
    cds.assign(i, j, k);
    if (null == descr)
      cds.setDescr("Con cod " + szCod);
    else
      cds.setDescr(descr);
    tree.add(cds);
    System.out.printf("\n----------Add %s -----------\n", szCod);
    StringBuilder sb = new StringBuilder();
    sb = tree.printAll(sb);
    System.out.println(sb.toString());
  }

}
