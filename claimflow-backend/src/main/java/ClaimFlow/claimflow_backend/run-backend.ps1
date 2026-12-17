# Get the .env file from the parent project folder
$envFile = Join-Path $PSScriptRoot "..\..\..\..\..\.env"

# Check whether .env exists
if (-not (Test-Path $envFile)) {
    Write-Host "ERROR: .env file not found!" -ForegroundColor Red
    exit 1
}

# Read MYSQL_PASSWORD from .env
$line = Get-Content $envFile |
    Where-Object { $_ -match '^\s*MYSQL_PASSWORD\s*=' } |
    Select-Object -First 1

if (-not $line) {
    Write-Host "ERROR: MYSQL_PASSWORD not found!" -ForegroundColor Red
    exit 1
}

# Extract the password
$filePassword = ($line -split '=', 2)[1].Trim().Trim('"').Trim("'")

# Set environment variables
$env:MYSQL_PASSWORD = $filePassword
$env:SPRING_DATASOURCE_PASSWORD = $filePassword

Write-Host "Database password loaded successfully!" -ForegroundColor Green

# Start Spring Boot
Write-Host "Starting ClaimFlow Backend..." -ForegroundColor Cyan

mvn spring-boot:run