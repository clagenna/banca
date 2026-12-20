package sm.clagenna.banca.dati.csv;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import sm.clagenna.banca.dati.Consts;
import sm.clagenna.banca.dati.DataModel;
import sm.clagenna.banca.dati.ETipoBanca;
import sm.clagenna.banca.dati.RigaBanca;
import sm.clagenna.stdcla.sql.Dataset;
import sm.clagenna.stdcla.sql.DtsRow;
import sm.clagenna.stdcla.utils.Utils;

public class CsvImportBancaCarisp extends CsvImportBanca {

  private static final Logger s_log = LogManager.getLogger(CsvImportBancaCarisp.class);

  public CsvImportBancaCarisp() {
    super();
  }

  public CsvImportBancaCarisp(Path p_fiCsv) {
    super(p_fiCsv);

  }

  @Override
  protected void init() {
    super.init();
    setTipoBanca(ETipoBanca.Carisp);
    //    setDelim(",");
    //    setBlankOnZero(true);
    //    setAbicaus("amazon");
    //    setCosto(0);
    //    setCodstat("10.01");
  }

  @Override
  public Logger getLogger() {
    return s_log;
  }

  @Override
  public Dataset importCSV() {
    s_log.debug("Import CSV file {}", getCsvFile().toString());
    setTipoFile("csv");
    firePropertyChange(Consts.EVT_PARSECSV, 0.);
    try (Dataset dts = new Dataset()) {
      dts.setIntToDouble(true);
      String szExt = Utils.getFileExtention(getCsvFile());

      switch (szExt) {
        case ".csv":
          setDtsCsv(dts.readcsv(getCsvFile()));
          break;

        case ".xls":
        case ".xlsx":
          setTipoFile(szExt.toLowerCase().replace(".", ""));
          setDtsCsv(dts.readexcel(getCsvFile()));
      }
      setDblQtaRows(dts.size());
      firePropertyChange(Consts.EVT_SIZEDTS, getDblQtaRows());
      s_log.debug("Readed {} recs from {}", getDblQtaRows(), getCsvFile().toString());
    } catch (Exception e) {
      s_log.error("Errore read csv, err={}", e.getMessage(), e);
    }
    return getDtsCsv();
  }

  @Override
  public List<RigaBanca> analizzaRigheCsvBanca() {
    Dataset dts = getDtsCsv();
    if (null == dts || dts.getQtaCols() == 0)
      throw new UnsupportedOperationException("CSV dataset not opened !");
    setRigheBanca(new ArrayList<RigaBanca>());
    Locale prevloc = Utils.getLocale();
    // firePropertyChange(Consts.EVT_FUNCTYPE, 0.);
    int nRow = 0;
    try {
      for (DtsRow row : dts.getRighe()) {
        firePropertyChange(Consts.EVT_DTSROW, (double) nRow++);
        studiaRiga(row);
      }
    } catch (Exception e) {
      s_log.error("Errore studia riga, err={}", e.getMessage(), e);
    } finally {
      Utils.setLocale(prevloc);
      firePropertyChange(Consts.EVT_ENDDTSROW, (double) dts.size());
      if ( !DataModel.isJunit())
        updateProgress(nRow, nRow);
      System.out.println("CsvImportBanca.analizzaBanca - " + Consts.EVT_ENDDTSROW);
    }
    return getRigheBanca();
  }

  /**
   * La carisp scrive nel suo CSV :<br/>
   * <p>
   * <table>
   * <caption>Estratto conto Carisp</caption>
   * <tr>
   * <th>Descrizione</th>
   * <th style="width: 80px; text-align: right;">Addebiti</th>
   * <th style="width: 80px; text-align: right;">Accrediti</th>
   * </tr>
   * <tr>
   * <td>RID - RIA SKY ABBONATO 4234650</td>
   * <td style="text-align: right;">-17.00</td>
   * <td style="text-align: right;">1,16</td>
   * </tr>
   * </table>
   * <p>
   * In questo caso il valore di dare deve essere normalizzato a 17.00
   * (positivo) e non -17.00 (negativo)
   *
   * @param darAvere
   *          il valore di "dare" o "avere" che deve essere normalizzato
   * @return il valore normalizzato "dare" o "avere".
   */
  @Override
  public Double normalizzaDareAvere(Double darAvere) {
    Double imp = darAvere;
    if (imp == null)
      imp = 0.;
    if (imp < 0)
      imp = -imp;
    return imp;
  }

}
