# Setup delle dipendenze per i test (JUnit 5 + Mockito)
$libDir = "$PSScriptRoot\lib"

# Verifica se la cartella lib esiste, altrimenti creala
if (-not (Test-Path $libDir)) {
    New-Item -ItemType Directory -Path $libDir | Out-Null
}

$libs = @(
    @{
        Name = "junit-platform-console-standalone-1.10.0.jar"
        Url  = "https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.0/junit-platform-console-standalone-1.10.0.jar"
    },
    @{
        Name = "mockito-core-5.11.0.jar"
        Url  = "https://repo1.maven.org/maven2/org/mockito/mockito-core/5.11.0/mockito-core-5.11.0.jar"
    },
    @{
        Name = "byte-buddy-1.14.12.jar"
        Url  = "https://repo1.maven.org/maven2/net/bytebuddy/byte-buddy/1.14.12/byte-buddy-1.14.12.jar"
    },
    @{
        Name = "byte-buddy-agent-1.14.12.jar"
        Url  = "https://repo1.maven.org/maven2/net/bytebuddy/byte-buddy-agent/1.14.12/byte-buddy-agent-1.14.12.jar"
    },
    @{
        Name = "objenesis-3.3.jar"
        Url  = "https://repo1.maven.org/maven2/org/objenesis/objenesis/3.3/objenesis-3.3.jar"
    }
)

Write-Host "Scaricamento delle librerie di test in $libDir..." -ForegroundColor Cyan

foreach ($lib in $libs) {
    $dest = Join-Path $libDir $lib.Name
    if (-not (Test-Path $dest)) {
        Write-Host "Scaricamento $($lib.Name)..."
        try {
            Invoke-WebRequest -Uri $lib.Url -OutFile $dest
            Write-Host " -> OK" -ForegroundColor Green
        }
        catch {
            Write-Host " -> ERRORE: $_" -ForegroundColor Red
        }
    } else {
        Write-Host "$($lib.Name) già presente." -ForegroundColor Gray
    }
}

Write-Host "Setup completato." -ForegroundColor Cyan

