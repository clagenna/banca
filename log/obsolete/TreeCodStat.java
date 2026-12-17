package sm.clagenna.banca.dati.cds;

import java.nio.file.Path;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import lombok.Data;
import lombok.EqualsAndHashCode;
import sm.clagenna.banca.dati.DataModel;
import sm.clagenna.banca.sql.SqlGest;
import sm.clagenna.banca.sql.SqlGestFactory;
import sm.clagenna.stdcla.sql.DBConn;

/**
 * Nodo {@link CodStat} radice responsabile per la serializzazione del intero
 * albero CodStat sia su:
 * <ul>
 * <li>file Excel</li>
 * <li>file CSV</li>
 * <li>database SQL</li>
 * </ul>
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class TreeCodStat extends CodStat {
  private static final Logger s_log = LogManager.getLogger(TreeCodStat.class);

  private Path      fileCodStats;
  private DataModel model;
  private DBConn    dbConn;
  private SqlGest   sqlGest;

  public TreeCodStat() {
    super();
    init();
  }

  private void init() {
    model = DataModel.getInst();
    if (null == model)
      return;
    dbConn = model.getDbConn();
    sqlGest = (SqlGest) SqlGestFactory.get(dbConn.getServerId());
    sqlGest.setDbconn(dbConn);
  }

  public CodStat readTreeCodStats() {
    clear();
    List<CodStat> lst = sqlGest.getListCodStat();
    lst.forEach(cds -> {
      CodStat nod = addNodo(cds.getDescr(), cds.getCodice());
      nod.setIdCodStat(cds.getIdCodStat());
    });
    return this;
  }
  
  public CodStat readTreeCodStats(Path pthCodStat) {
    setFileCodStats(pthCodStat);
    importFrom(pthCodStat);
    s_log.debug("Letto import CodStat {} con {} records", pthCodStat.toAbsolutePath().toString(), getSize());
    return this;
  }

  public void clearTotali() {
    List<CodStat> lst = toList();
    lst.forEach(cds -> cds.clearTotale());
  }

}
