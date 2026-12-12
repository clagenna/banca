package prova.stat2;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public class ProvaSaliScendi0 {

  private CdStat root;

  @Test
  public void doTheJob() {

    addNodo(1);
    addNodo(1, 2);
    addNodo(1, 3);
    addNodo(1, 2, 3);
    addNodo(1, 2, 3, 4);
    addNodo(1, 3, 4);
    addNodo(1, 3, 4, 5);
    addNodo(1, 3, 4, 6);
    // qui esco dai gangheri (filgi di 01.03.03)
    addNodo(1, 3, 3, 5);
    addNodo(1, 3, 3, 6);
    System.out.println(root);
    // faccio spostamenti su e giu' per la struttura ad albero

    // Caso 1: con lo stesso livello
    CdStat nodoDa = root.find("01.03.03");
    assertTrue(nodoDa != null);
    CdStat nodoA = root.find("01.02.03");
    assertTrue(nodoA != null);
    root.spostaNodo(nodoDa, nodoA);
    
    // Caso 2: con livello piu' corto (discesa)
    nodoDa = root.find("01.03.03");
    assertTrue(nodoDa != null);
    nodoA = root.find("01.02");
    assertTrue(nodoA != null);
    root.spostaNodo(nodoDa, nodoA);
    
    // Caso 3: con livello piu' corto (discesa)
    nodoDa = root.find("01.03.03");
    assertTrue(nodoDa != null);
    nodoA = root.find("01.03.04.06");
    assertTrue(nodoA != null);
    root.spostaNodo(nodoDa, nodoA);
  }

  private void addNodo(int... arrcd) {
    if (null == root)
      root = new CdStat();
    CdStat nodo = new CdStat(arrcd);
    root.addNodo(nodo);
  }
}
