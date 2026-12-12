package prova.stat2;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import org.junit.jupiter.api.Test;

import sm.clagenna.banca.dati.cds.CodStat;
import sm.clagenna.stdcla.utils.sys.ex.DatasetException;

public class ProvaCodStatSoloJUnit {
  @SuppressWarnings("unused")
  private static final String CSZ_FILE_CODSTAT_in  = "dati/codstat_In.csv";
  private static final String CSZ_FILE_CODSTAT_out = "dati/codstat_Out.csv";
  private CodStat             radice;

  @Test
  public void doTheJob() throws IOException, DatasetException {
    CodStat.setMaxStringRows(0);
    costruisciAlbero();
    exportCodStat();
    spostaNodi();
    costruisciAlbero();
    cancellazioneNodi();
    importaCodStat();
  }

  private void costruisciAlbero() {
    int k = 100;
    if (radice == null)
      radice = new CodStat();
    else
      radice.clear();
    radice.addNodo("nonno 6", 6).setIdCodStat(k++);
    radice.addNodo("padre 6.1", 6, 1).setIdCodStat(k++);
    radice.addNodo("Figlio 6.1.1", 6, 1, 1).setIdCodStat(k++);
    radice.addNodo("Padre 6.2", 6, 2).setIdCodStat(k++);
    radice.addNodo("Figlio 6.2.1", "6.2.1").setIdCodStat(k++);
    radice.addNodo("Figlio 6.2.2", 6, 2, 2).setIdCodStat(k++);
    radice.addNodo("padre 6.4", 6, 4).setIdCodStat(k++);
    radice.addNodo("nonno 7", 7).setIdCodStat(k++);
    radice.addNodo("padre 7.1", 7, 1).setIdCodStat(k++);
    radice.addNodo("padre 7.2", 7, 2).setIdCodStat(k++);
    radice.addNodo("figlio 7.2.1", 7, 2, 1).setIdCodStat(k++);
    radice.addNodo("figlio 10.13.07", "10.13.7").setIdCodStat(k++);
    radice.addNodo("figlio 10.13.07.03", 10, 13, 7, 3).setIdCodStat(k++);
    radice.addNodo("figlio 10.13.07.04", 10, 13, 7, 4).setIdCodStat(k++);
  }

  private void importaCodStat() throws IOException {
    System.out.println("\n" + "-".repeat(80));
    System.out.println("       Import Nodi da CSV File=" + CSZ_FILE_CODSTAT_out);
    List<String> result = Files.readAllLines(Paths.get(CSZ_FILE_CODSTAT_out));
    result.forEach(System.out::println);
    System.out.println("-".repeat(80));
    CodStat cds = new CodStat();
    cds.importFromCsv(CSZ_FILE_CODSTAT_out);
    System.out.println(cds.toTreeString());
    System.out.println("-".repeat(80));
  }

  private void exportCodStat() {
    System.out.println(radice.toTreeString());
    try {
      radice.exportToCsv(CSZ_FILE_CODSTAT_out);
    } catch (DatasetException e) {
      e.printStackTrace();
    }
  }

  private void spostaNodi() {
    System.out.println("\n" + "-".repeat(80));
    System.out.println("       Sposto Nodi");
    System.out.println(radice.toTreeString());
    spostaNodo("6.1.1", "10.13.7"); // a salire di 1 livelli
    spostaNodo("6.2.1", "10.13"); // a parita di livello
    spostaNodo("6.2.2", "7.2"); // a parita di livello
    spostaNodo("10.13.07.03", "10"); // a discendere di 2 livelli
    spostaNodo("10.13.07.04", "06"); // a discendere di 2 livelli + clash di codice (6.4)
    System.out.println(radice.toTreeString());
    System.out.println("-".repeat(80));
  }

  private void spostaNodo(String szNodoDa, String szNodoA) {
    CodStat nodoDa = radice.find(szNodoDa);
    assert nodoDa != null;
    CodStat nodoA = radice.find(szNodoA);
    assert nodoA != null;
    radice.spostaNodo(nodoDa, nodoA);
  }

  private void cancellazioneNodi() {
    System.out.println("\n" + "-".repeat(80));
    System.out.println("       Cancellazione Nodi");
    radice.delete("6.1.1");
    radice.delete("6.2");
    radice.delete("7.2");
    System.out.println(radice.toTreeString());
    radice.getLiDeleted().forEach(n -> System.out.println("  Cancellato: " + n));
    System.out.println("-".repeat(80));
  }
}
