# Windows Sandbox offline: Oracle JDK 25 + JavaFX 25

## Scopo
Ambiente temporaneo e isolato di Windows 11 per collaudare applicazioni Java/JavaFX, predisposto all'avvio **senza scaricare software da Internet**. La configurazione usa file di installazione presenti sul PC host e li rende visibili alla Sandbox mediante una cartella mappata in sola lettura.

## Configurazione collaudata

| Elemento | Ultimo esito verificato |
| --- | --- |
| JDK | Oracle JDK **25.0.2** (Java e `javac`) |
| `JAVA_HOME` | `C:\Java\jdk25` |
| JavaFX SDK | **25.0.5** |
| `JAVAFX_HOME` | `C:\Java\JavaFX\javafx-sdk-25.0.5` |
| `PATH_TO_FX` | `C:\Java\JavaFX\javafx-sdk-25.0.5\lib` |
| PowerShell nella Sandbox | Windows PowerShell **5.1.26100.10248** |
| Account nella Sandbox | `WDAGUtilityAccount` |
| Rete | Disabilitata nella configurazione offline proposta |

> **Importante:** i numeri di versione dipendono dai file locali utilizzati. Il suffisso nel nome del file Oracle (`jdk-25_windows-x64_bin.exe`) non garantisce che il contenuto sia l'ultima patch; il pacchetto effettivamente collaudato installa la 25.0.2.

## File da conservare sul computer principale

```text
C:\SandboxScripts\
  Java25Offline.wsb
  InstallJavaOffline.ps1
  TestInstallJava.bat
  jdk-25_windows-x64_bin.exe
  javafx-25_windows-x64_bin-sdk.zip
```

`TestPowerShell.ps1` e `LaunchJavaOffline.cmd` sono stati usati durante il troubleshooting, ma **non sono necessari** nel flusso finale, che richiama direttamente lo script PowerShell da `LogonCommand`.

## Configurazione del file `.wsb`

La struttura di riferimento è:

```xml
<Configuration>
  <Networking>Disable</Networking>
  <MemoryInMB>4096</MemoryInMB>
  <MappedFolders>
    <MappedFolder>
      <HostFolder>C:\SandboxScripts</HostFolder>
      <SandboxFolder>C:\SandboxScripts</SandboxFolder>
      <ReadOnly>true</ReadOnly>
    </MappedFolder>
  </MappedFolders>
  <LogonCommand>
    <Command>C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe -NoProfile -ExecutionPolicy Bypass -File C:\SandboxScripts\InstallJavaOffline.ps1</Command>
  </LogonCommand>
</Configuration>
```

**Nota:** la chiamata diretta al percorso completo di `powershell.exe` è quella verificata funzionante. La soluzione intermedia che lanciava `LaunchJavaOffline.cmd` non ha funzionato in avvio automatico, sebbene il batch funzionasse manualmente.

## Cosa fa `InstallJavaOffline.ps1`

1. Imposta `$ErrorActionPreference = "Stop"` e individua la cartella dei pacchetti tramite `$PSScriptRoot` (nella Sandbox: `C:\SandboxScripts`). Il processo parte con directory corrente `C:\Windows\system32`, quindi è importante **non usare percorsi relativi**.
2. Crea una directory di log scrivibile e richiama `Start-Transcript` (nella diagnosi ha funzionato `C:\JavaTest\InstallJavaOffline.log`, dopo aver creato la directory).
3. Copia l'eseguibile Oracle JDK dalla cartella mappata alla directory temporanea locale.
4. Crea la configurazione per l'installer Oracle con `INSTALL_SILENT=Enable`, `INSTALLDIR=C:\Java\jdk25`, `REBOOT=Disable` e avvia l'EXE con `/s` e `INSTALLCFG`, attendendo l'uscita e verificando il codice di ritorno.
5. Configura `JAVA_HOME` e aggiunge `C:\Java\jdk25\bin` al `PATH` dell'utente, oltre che alla sessione di installazione.
6. Estrae lo ZIP JavaFX in `C:\Java\JavaFX`, individua la sottocartella effettiva che contiene `lib\javafx.controls.jar` e configura `JAVAFX_HOME` e `PATH_TO_FX`.
7. Verifica `java -version`, `javac -version` e i moduli JavaFX, quindi chiude la trascrizione.

### Parametri di installazione Oracle

Formato del file di configurazione usato:

```ini
INSTALL_SILENT=Enable
INSTALLDIR=C:\Java\jdk25
REBOOT=Disable
```

Esempio di invocazione da PowerShell (`$localInstaller` e `$configFile` sono file locali temporanei):

```powershell
$process = Start-Process -FilePath $localInstaller `
  -ArgumentList @('/s', "INSTALLCFG=$configFile") `
  -Wait -PassThru
if ($process.ExitCode -ne 0) {
    throw "Installer JDK fallito: $($process.ExitCode)"
}
```

L'installer Oracle richiede privilegi adeguati. **Non assumere** che un installer differente o una nuova versione dell'EXE si comporti nello stesso modo: controllare i log e il codice d'uscita.

## Come avviare

Sul PC principale, in PowerShell:

```powershell
Start-Process 'C:\SandboxScripts\Java25Offline.wsb'
```

La Sandbox è effimera: alla sua chiusura le installazioni e i file interni vengono eliminati. La cartella mappata è in sola lettura lato Sandbox, quindi gli script e i pacchetti locali del computer principale rimangono disponibili per l'avvio successivo.

## Test dopo l'avvio

In `cmd.exe` **all'interno della Sandbox**:

```cmd
java -version
javac -version
echo %JAVA_HOME%
echo %JAVAFX_HOME%
echo %PATH_TO_FX%
where java.exe
java --module-path "%PATH_TO_FX%" --list-modules | findstr /i javafx
```

L'ultimo test ha mostrato, fra gli altri, i moduli `javafx.base`, `javafx.controls`, `javafx.fxml`, `javafx.graphics`, `javafx.media`, `javafx.swing`, `javafx.web`, `jfx.incubator.input` e `jfx.incubator.richtext`, tutti alla versione **25.0.5** (tranne `javafx.swt`, visualizzato come modulo automatico senza versione).

Per verificare anche l'effettivo avvio di una GUI, eseguire un piccolo programma JavaFX che apra uno `Stage`. L'elenco dei moduli da solo attesta il loro rilevamento, non l'intera pipeline grafica.

## Diagnostica e problemi già risolti

- **La Sandbox si avvia ma lo script non sembra partire:** verificare `LogonCommand`, il percorso completo PowerShell e la presenza dei file nella cartella mappata. Un test minimale con `cmd.exe /c mkdir C:\JavaTest` ha dimostrato che `LogonCommand` funzionava; anche uno script PowerShell di prova ha funzionato.
- **Nessun file di log:** evitare inizialmente `C:\InstallJavaOffline.log`, che ha dato `Accesso negato` durante i test. Creare prima una directory scrivibile e registrare in quella. `Start-Transcript` è stato verificato funzionante in `C:\JavaTest`.
- **Il batch CMD funziona manualmente ma non all'avvio:** usare la chiamata **diretta** allo script PowerShell nel `.wsb`, senza il launcher CMD intermedio.
- **Le variabili non compaiono subito in una console esistente:** verificare i valori correnti e quelli persistenti dell'utente con `reg query HKCU\Environment /v JAVA_HOME`; le console già aperte possono avere un ambiente precedente.
- **Installazione online precedente:** `Invoke-WebRequest` non completava lo scaricamento, mentre `curl.exe` funzionava. **Questa configurazione offline non usa alcun download**, quindi quel problema è eliminato.
- **`JAVA_HOME` e `PATH_TO_FX`:** puntare rispettivamente alla radice del JDK e alla cartella `lib` di JavaFX; non confondere `JAVAFX_HOME` (radice SDK) e `PATH_TO_FX` (cartella `lib`).

## Aggiornamenti futuri

Per usare patch più recenti, sostituire i due file di distribuzione nella cartella host mantenendo i nomi attesi dallo script (oppure aggiornare i riferimenti nello script). Verificare di nuovo `java -version`, `javac -version` e l'elenco dei moduli JavaFX. Eventuali cambiamenti dell'installer Oracle potrebbero richiedere una revisione delle opzioni silenziose.

## Fonti

- Microsoft: [Windows Sandbox, esempi di configurazione](https://learn.microsoft.com/en-us/windows/security/application-security/application-isolation/windows-sandbox/windows-sandbox-sample-configuration)
- Oracle: [Installazione JDK 25 su Windows](https://docs.oracle.com/en/java/javase/25/install/installation-jdk-microsoft-windows-platforms.html)
- Oracle: [Configurazione installer JDK](https://docs.oracle.com/en/java/javase/25/install/installation-jdk-configuration-file.html)
- OpenJFX: [Guida JavaFX SDK](https://openjfx.io/openjfx-docs/index.html)

*README ricostruito dai test eseguiti e dai percorsi indicati durante la configurazione; non sostituisce una copia dei file `.wsb`, `.ps1` e degli installer realmente collaudati.*
