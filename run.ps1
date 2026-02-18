# PowerShell script to run the game

Write-Host "Starting Dungeon Game..." -ForegroundColor Green
Set-Location out
java Main
Set-Location ..
Read-Host "Press Enter to exit"
