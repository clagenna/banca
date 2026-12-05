package prova.stat2;

import org.junit.jupiter.api.Test;

public class ProvaCdStat2 {

  private CdStat2 radice;

  @Test
  public void doTheJob() {
    CdStat2.setMaxStringRows(0);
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
    radice.addNodo("figlio 10.13.07.03", 10, 13, 7, 3);
    radice.addNodo("figlio 10.13.07.04", 10, 13, 7, 4);

    // !!!!  --- // attenzione allo scontro di codici ---
    // 6.2.1 e 7.2.1 !
    System.out.println(radice.toTreeString());
    spostaNodo("6.1.1", "10.13.7"); // a salire di 1 livelli
    spostaNodo("6.2.1", "10.13"); // a parita di livello
    spostaNodo("6.2.2", "7.2"); // a parita di livello
    spostaNodo("10.13.07.03", "10"); // a discendere di 2 livelli
    spostaNodo("10.13.07.04", "06"); // a discendere di 2 livelli + clash di codice (6.4)
    System.out.println(radice.toTreeString());
  }

  private void spostaNodo(String szNodoDa, String szNodoA) {
    CdStat2 nodoDa = radice.find(szNodoDa);
    assert nodoDa != null;
    CdStat2 nodoA = radice.find(szNodoA);
    assert nodoA != null;
    radice.spostaNodo(nodoDa, nodoA);
  }
}
