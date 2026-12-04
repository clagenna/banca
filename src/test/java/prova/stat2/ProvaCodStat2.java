package prova.stat2;

import org.junit.jupiter.api.Test;

import sm.clagenna.banca.dati.CodStat;
import sm.clagenna.banca.dati.DataModel;
import sm.clagenna.banca.dati.TreeCodStat;
import sm.clagenna.stdcla.utils.AppProperties;

public class ProvaCodStat2 {

  private TreeCodStat tree;
  private DataModel   model;

  @Test
  public void doTheJob() {
    AppProperties.setSingleton(false);
    model = new DataModel();
    model.initApp(null);
    tree = new TreeCodStat();
    aggiungi(2, 4, 6, "figlio 2->4->6 primo");
    aggiungi(1, 1, 7, "figlio 1->1->7 secondo");
    aggiungi(1, 2, 0, "padre 1->2 primo");
    aggiungi(1, 0, 0, "nonno 1 primo");
    aggiungi(2, 0, 0, "nonno 2 primo");
    //    try {
    //      aggiungi(2, 0, 22, "Fake  liv=3");
    //    } catch (Exception e) {
    //      e.printStackTrace();
    //    }

    System.out.println("\n---------- Tree Cod Stat DB -----------");
    tree = model.getCodStatData();
    StringBuilder sb = new StringBuilder();
    System.out.println(tree.printAll(sb).toString());
    String szFind = "99";
    CodStat cds = tree.find(szFind);
    cds.somma(234.0, 0.);
    cds.somma(66., 345.0);
    System.out.printf("Cerco \"%s\" trovo %s\n", szFind, cds);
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
