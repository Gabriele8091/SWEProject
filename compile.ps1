# Compile all Java sources under src/ into the out/ directory
param(
    [string]$SourceDir = "src",
    [string]$OutDir = "out"
)

# Create output dir if missing
if (-not (Test-Path -Path $OutDir)) {
    New-Item -ItemType Directory -Path $OutDir | Out-Null
}

# Collect sources
$sources = Get-ChildItem -Path $SourceDir -Recurse -Filter *.java -ErrorAction SilentlyContinue | ForEach-Object { $_.FullName }
if (-not $sources -or $sources.Count -eq 0) {
    Write-Output "No Java source files found under '$SourceDir'. Nothing to compile."
    exit 0
}

# Run javac
try {
    Write-Output "Compiling $($sources.Count) source file(s) to '$OutDir'..."
    & javac -d $OutDir $sources
    if ($LASTEXITCODE -ne 0) {
        Write-Error "javac failed with exit code $LASTEXITCODE"
        exit $LASTEXITCODE
    }
    Write-Output "Compilation finished. Classes are in: $OutDir"
} catch {
    Write-Error "Compilation failed: $_"
    exit 1
}
