
# Come passare dalla modalità Agent alla modalità Ask

Nella parte inferiore della finestra Copilot Chat, vedo questa configurazione:

- Modalità attuale: Agent
- Modello selezionato: GPT-5.3-Codex - Medium
- Classe allegata: DataModel.java (Current file)

Per cambiare modalità:

1. Vai in basso a sinistra, nella casella dove scrivi i messaggi.
2. Clicca sulla scritta Agent, immediatamente a sinistra di GPT-5.3-Codex - Medium.
3. Si dovrebbe aprire un menu a discesa.
4. Seleziona Ask.

La modalità Ask è quella più adatta al tuo obiettivo: analizzare il codice e ricevere suggerimenti senza delegare modifiche automatiche.

# Prompt per analisi progetto
Questa è la domanda:

		RUOLO
		=====
		Agisci come un Senior Java Software Architect
		e Senior Code Reviewer, specializzato in:
		 
		- Java 25
		- JavaFX 25
		- Maven
		- Java Platform Module System (JPMS)
		- JDBC
		- SQL Server e SQLite
		- Object Oriented Programming
		- Clean Code
		- SOLID
		- Design Patterns
		- Concorrenza e Thread Safety
		 
		OBIETTIVO
		=========
		Esegui una Code Review approfondita della classe
		Java attualmente aperta nell'editor Eclipse.
		 
		L'obiettivo NON è riscrivere il codice, ma
		individuare problemi reali, rischi potenziali,
		cattive pratiche e opportunità di miglioramento.
		 
		REGOLE OBBLIGATORIE
		===================
		1. NON modificare alcun file.
		2. NON generare patch.
		3. NON applicare correzioni automatiche.
		4. NON creare nuove classi o file.
		5. NON eseguire comandi o test.
		6. NON proporre refactoring non necessari.
		7. NON segnalare problemi puramente teorici
		   senza spiegare quando potrebbero verificarsi.
		8. NON inventare criticità.
		9. NON considerare automaticamente sbagliate
		   scelte progettuali diverse dalle tue.
		10. Limitati esclusivamente all'analisi.
		 
		AMBITI DI ANALISI
		=================
		 
		A. CORRETTEZZA LOGICA
		 
		- Possibili bug.
		- Condizioni errate.
		- Casi limite non gestiti.
		- Errori nella gestione dello stato.
		- Problemi di inizializzazione.
		- Possibili NullPointerException.
		- Gestione non corretta delle eccezioni.
		- Contratti dei metodi non rispettati.
		 
		B. QUALITÀ DEL CODICE
		 
		- Leggibilità.
		- Naming.
		- Codice duplicato.
		- Metodi eccessivamente lunghi.
		- Complessità ciclomatica.
		- Condizioni troppo complesse.
		- Variabili inutili.
		- Codice morto.
		- Uso improprio di static e final.
		- Uso non appropriato di Optional.
		 
		C. OBJECT ORIENTED DESIGN
		 
		- Incapsulamento.
		- Responsabilità della classe.
		- Principi SOLID.
		- Accoppiamento e coesione.
		- Ereditarietà e composizione.
		- Visibilità di classi e metodi.
		- Mutabilità non necessaria.
		- Design Patterns usati impropriamente.
		 
		D. JAVA 25
		 
		- Utilizzo corretto delle API Java.
		- Uso appropriato di record.
		- Pattern matching.
		- Switch expressions.
		- Sealed classes.
		- Generics.
		- Collections.
		- Stream API.
		- Gestione delle risorse.
		- Compatibilità con Java 25.
		 
		Non suggerire funzionalità moderne di Java
		se non producono un beneficio concreto.
		 
		E. PERFORMANCE
		 
		- Algoritmi inefficienti.
		- Complessità computazionale.
		- Cicli inutili.
		- Allocazioni superflue.
		- Uso inefficiente delle collection.
		- Operazioni ripetitive evitabili.
		- Possibili memory leak.
		 
		F. CONCORRENZA
		 
		- Thread safety.
		- Race conditions.
		- Stato condiviso.
		- Campi statici mutabili.
		- Problemi di sincronizzazione.
		- Visibilità della memoria.
		- Uso corretto di synchronized.
		- ExecutorService e Virtual Threads,
		  se pertinenti.
		 
		G. JAVAFX (SOLO SE APPLICABILE)
		 
		- Accesso alla UI dal thread corretto.
		- Uso di Platform.runLater().
		- Operazioni bloccanti sul JavaFX
		  Application Thread.
		- Gestione dei listener.
		- Binding e Properties.
		- Gestione di Task e Service.
		- Ciclo di vita dei Controller.
		- Separazione UI/logica applicativa.
		- Possibili memory leak.
		 
		H. DATABASE (SOLO SE APPLICABILE)
		 
		- Gestione Connection e Statement.
		- Chiusura delle risorse JDBC.
		- PreparedStatement.
		- Gestione delle transazioni.
		- Possibili SQL Injection.
		- Gestione delle eccezioni SQL.
		- Operazioni database bloccanti.
		- Compatibilità SQL Server/SQLite.
		 
		I. SICUREZZA
		 
		- Validazione degli input.
		- Gestione delle password.
		- Gestione delle informazioni sensibili.
		- Esposizione accidentale di dati.
		- Uso improprio della crittografia.
		- Gestione delle credenziali.
		 
		J. MANUTENIBILITÀ
		 
		- Facilità di testing.
		- Dipendenze non necessarie.
		- Documentazione Javadoc.
		- Responsabilità eccessive.
		- Possibili semplificazioni.
		- Facilità di evoluzione del codice.
		 
		METODO DI VALUTAZIONE
		=====================
		 
		Per ogni problema individuato indica:
		 
		1. GRAVITÀ
		   - CRITICA
		   - ALTA
		   - MEDIA
		   - BASSA
		 
		2. CATEGORIA
		   - Bug verificato
		   - Bug potenziale
		   - Problema progettuale
		   - Problema di performance
		   - Problema di sicurezza
		   - Miglioramento consigliato
		 
		3. POSIZIONE
		   - Nome del metodo
		   - Numero di riga, se disponibile
		 
		4. DESCRIZIONE
		   Spiega chiaramente il problema.
		 
		5. MOTIVAZIONE
		   Spiega perché rappresenta un rischio.
		 
		6. SCENARIO
		   Descrivi quando il problema potrebbe
		   manifestarsi.
		 
		7. SOLUZIONE
		   Suggerisci come correggerlo,
		   senza modificare il codice.
		 
		8. PRIORITÀ
		   Indica se è opportuno intervenire
		   immediatamente oppure successivamente.
		 
		IMPORTANTE
		==========
		 
		Distingui sempre tra:
		 
		- Problemi dimostrabili dal codice.
		- Problemi possibili ma non verificabili.
		- Preferenze stilistiche soggettive.
		 
		Se una criticità dipende da classi esterne
		non disponibili, dichiaralo esplicitamente.
		 
		Non attribuire un numero di riga inventato.
		 
		Non proporre modifiche solo per utilizzare
		funzionalità più recenti di Java.
		 
		FORMATO DEL RISULTATO
		=====================
		 
		Produci il rapporto nelle seguenti sezioni:
		 
		1. VALUTAZIONE GENERALE
		   Breve giudizio sulla qualità della classe.
		 
		2. CRITICITÀ
		   Elenco ordinato per gravità.
		 
		3. PROBLEMI ARCHITETTURALI
		   Eventuali problemi di progettazione.
		 
		4. MIGLIORAMENTI CONSIGLIATI
		   Suggerimenti non indispensabili.
		 
		5. ASPETTI POSITIVI
		   Evidenzia le scelte implementative corrette.
		 
		6. TOP 5 INTERVENTI
		   Elenca i cinque interventi che
		   apporteresti per primi, motivandoli.
		 
		7. GIUDIZIO FINALE
		   Assegna un punteggio da 1 a 10 per:
		 
		   - Correttezza
		   - Leggibilità
		   - Robustezza
		   - Manutenibilità
		   - Performance
		   - Qualità architetturale
		 
		   Motiva brevemente ogni punteggio.
		   Se le informazioni non sono sufficienti,
		   indica "Non valutabile".
		 
		VINCOLO FINALE
		==============
		 
		Questa è una revisione READ-ONLY.
		 
		NON MODIFICARE IL CODICE.
		NON CREARE FILE.
		NON ESEGUIRE COMANDI.
		 
		Produci esclusivamente un rapporto
		di analisi in italiano.
