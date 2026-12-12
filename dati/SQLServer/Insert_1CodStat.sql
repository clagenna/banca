USE Banca
GO

SELECT * FROM movimenti
WHERE idCodStat NOT IN ( 
    SELECT idCodStat FROM CodiciStat )

SET IDENTITY_INSERT dbo.CodiciStat ON;

-- 2. Esegui l'inserimento specificando obbligatoriamente l'elenco delle colonne
INSERT INTO dbo.CodiciStat (idCodStat, codstat, descrstat)
VALUES (8, '01.10', 'Alri');

-- 3. Riabilita subito il normale funzionamento progressivo
SET IDENTITY_INSERT dbo.CodiciStat OFF;

ALTER TABLE Movimenti WITH CHECK ADD CONSTRAINT fk_CodStat_Movim   FOREIGN KEY (idCodStat)
   REFERENCES CodiciStat(idCodStat)