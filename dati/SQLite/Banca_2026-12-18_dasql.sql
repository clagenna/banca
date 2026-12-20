--
-- File generato con SQLiteStudio v3.4.4 su ven dic 18 17:04:56 2026
--
-- Codifica del testo utilizzata: System
--
PRAGMA foreign_keys = off;
BEGIN TRANSACTION;

-- Tabella: causali
DROP TABLE IF EXISTS causali;

CREATE TABLE IF NOT EXISTS causali (
    abicaus   TEXT,
    descrcaus TEXT,
    costo     INTEGER,
    PRIMARY KEY (
        abicaus
    )
);


-- Tabella: CodiciStat
DROP TABLE IF EXISTS CodiciStat;

CREATE TABLE IF NOT EXISTS CodiciStat (
    idCodStat INTEGER,
    codstat   TEXT,
    descrstat TEXT,
    PRIMARY KEY (
        idCodStat
    )
);


-- Tabella: descr2stat
DROP TABLE IF EXISTS descr2stat;

CREATE TABLE IF NOT EXISTS descr2stat (
    id          INTEGER,
    descrizione TEXT,
    codstat     TEXT,
    embedding   TEXT,
    PRIMARY KEY (
        id
    )
);


-- Tabella: impFiles
DROP TABLE IF EXISTS impFiles;

CREATE TABLE IF NOT EXISTS impFiles (
    id       INTEGER,
    filename TEXT,
    reldir   TEXT,
    size     INTEGER,
    qtarecs  INTEGER,
    dtmin    TEXT,
    dtmax    TEXT,
    ultagg   TEXT,
    PRIMARY KEY (
        id
    )
);


-- Tabella: movimenti
DROP TABLE IF EXISTS movimenti;

CREATE TABLE IF NOT EXISTS movimenti (
    id        INTEGER,
    tipo      TEXT,
    idfile    INTEGER,
    dtmov     TEXT,
    dtval     TEXT,
    dare      REAL,
    avere     REAL,
    descr     TEXT,
    abicaus   TEXT,
    cardid    TEXT,
    idCodStat INTEGER,
    PRIMARY KEY (
        id
    ),
    FOREIGN KEY (
        idfile
    )
    REFERENCES impFiles (id) ON DELETE NO ACTION
                             ON UPDATE NO ACTION
);


-- Vista: listaMovimenti
DROP VIEW IF EXISTS listaMovimenti;
CREATE VIEW IF NOT EXISTS listaMovimenti AS
    SELECT tipo,
           id,
           idfile,
           dtmov,
           dtval,
           strftime('%Y.%m', mo.dtmov) AS movstr,
           strftime('%Y.%m', mo.dtval) AS valstr,
           dare,
           avere,
           cardid,
           descr,
           mo.abicaus,
           ca.descrcaus,
           ca.costo,
           mo.idCodStat,
           cs.codstat,
           cs.descrstat,
           0 AS flag
      FROM movimenti mo
           LEFT OUTER JOIN
           causali ca ON mo.abicaus = ca.abicaus
           LEFT OUTER JOIN
           CodiciStat cs ON mo.idCodStat = cs.idCodStat;


-- Vista: MovimentiDoppi
DROP VIEW IF EXISTS MovimentiDoppi;
CREATE VIEW IF NOT EXISTS MovimentiDoppi AS
WITH grup (
        conta,
        tipo,
        dtmov,
        dare,
        avere
    )
    AS (
        SELECT count( * ) AS conta,
               tipo,
               dtmov,
               dare,
               avere
          FROM listaMovimenti
         GROUP BY tipo,
                  dtmov,
                  dare,
                  avere
    )
    SELECT li.*
      FROM listaMovimenti li
           INNER JOIN
           grup ON li.tipo = grup.tipo AND 
                   li.dtmov = grup.dtmov AND 
                   li.dare = grup.dare AND 
                   li.avere = grup.avere
     WHERE 1 = 1 AND 
           grup.conta > 1 AND 
           (grup.dare + grup.avere) >= 0;


COMMIT TRANSACTION;
PRAGMA foreign_keys = on;
