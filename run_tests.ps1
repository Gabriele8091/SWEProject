# Configurazione percorsi
$projectRoot = $PSScriptRoot
$srcDir = "$projectRoot\src"
$testDir = "$projectRoot\test"
$libDir = "$projectRoot\lib"
$outDir = "$projectRoot\out"
$testOutDir = "$projectRoot\out\test"

# Configurazione JAVA (cerchiamo di usare il JDK di IntelliJ se disponibile)
$jdkPath = "C:\Users\edoar\.jdks\ms-21.0.8\bin"
if (Test-Path $jdkPath) {
    $javac = "$jdkPath\javac.exe"
    $java = "$jdkPath\java.exe"
} else {
    $javac = "javac"
    $java = "java"
}

# Assicuriamoci che esistano le cartelle di output
if (-not (Test-Path $outDir)) { New-Item -ItemType Directory -Path $outDir | Out-Null }
if (-not (Test-Path $testOutDir)) { New-Item -ItemType Directory -Path $testOutDir | Out-Null }

# Classpath per la compilazione e l'esecuzione
$libs = Get-ChildItem "$libDir\*.jar" | ForEach-Object { $_.FullName }
$classpath = ($libs -join ";") + ";$outDir;$testOutDir"

Write-Host "Compilazione sorgenti..." -ForegroundColor Cyan
# Compiliamo i sorgenti principali in out/
$sources = Get-ChildItem -Recurse "$srcDir\*.java" | ForEach-Object { $_.FullName }
if ($sources) {
    & $javac -cp "$classpath" -d "$outDir" $sources
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Errore di compilazione sorgenti!" -ForegroundColor Red
        exit 1
    }
}

Write-Host "Compilazione test..." -ForegroundColor Cyan
# Compiliamo i test in out/test, includendo il classpath delle librerie e dei sorgenti
$tests = Get-ChildItem -Recurse "$testDir\*.java" | ForEach-Object { $_.FullName }
if ($tests) {
    & $javac -cp "$classpath" -d "$testOutDir" $tests
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Errore di compilazione test!" -ForegroundColor Red
        exit 1
    }
} else {
    Write-Host "Nessun file di test trovato in $testDir" -ForegroundColor Red
    exit 1
}

Write-Host "Esecuzione test..." -ForegroundColor Cyan
# Eseguiamo i test con JUnit Console Launcher
& $java -jar "$libDir\junit-platform-console-standalone-1.10.0.jar" `
    -cp "$classpath" `
    --scan-classpath `
    --reports-dir="$outDir\test-reports"

if ($LASTEXITCODE -eq 0) {
    Write-Host "Tutti i test completati con successo!" -ForegroundColor Green
} else {
    Write-Host "Alcuni test hanno fallito." -ForegroundColor Red
}



