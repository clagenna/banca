package prova.stat2;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import sm.clagenna.stdcla.utils.Utils;

public class ProvaCodStatCla {

  private CodStatCla root;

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
    CodStatCla nodoDa = root.get("01.03.03");
    assertTrue(nodoDa != null);
    CodStatCla nodoA = root.get("01.02.03");
    assertTrue(nodoA != null);
    root.moveNodo(nodoDa, nodoA);

    // Caso 2: con livello piu' corto (discesa)
    nodoDa = root.get("01.03.03");
    assertTrue(nodoDa != null);
    nodoA = root.get("01.02");
    assertTrue(nodoA != null);
    root.moveNodo(nodoDa, nodoA);

    // Caso 3: con livello piu' corto (discesa)
    nodoDa = root.get("01.03.03");
    assertTrue(nodoDa != null);
    nodoA = root.get("01.03.04.06");
    assertTrue(nodoA != null);
    root.moveNodo(nodoDa, nodoA);
  }

  private void addNodo(Integer... arrcd) {
    if (null == root)
      root = new CodStatCla();
    String szCod = Utils.arrayToString(arrcd, ".");
    CodStatCla nodo = root.addNodo(szCod);
    nodo.setDescrizione("Nodo add : " + szCod);
    System.out.println("\naddNodo: " + szCod + " -> " + nodo);
    System.out.println(root.toTreeString());
  }
}
