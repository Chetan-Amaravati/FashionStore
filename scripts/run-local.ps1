<#
.SYNOPSIS
    Builds and runs FashionStore locally on Apache Tomcat 10.1 (http://localhost:8080).
#>
param(
    [switch]$Build,
    [string]$TomcatHome = "C:\Users\cheta\.gemini\antigravity\brain\cecffc1b-3624-41fb-a5b5-59ad00d23b60\scratch\apache-tomcat-10.1.34",
    [string]$JavaHome = "C:\Program Files\Java\jdk-21.0.11"
)

$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $PSScriptRoot
Set-Location $ProjectRoot

if (Test-Path $JavaHome) {
    $env:JAVA_HOME = $JavaHome
}
$env:CATALINA_HOME = $TomcatHome
$env:CATALINA_BASE = $TomcatHome

# Load .env variables if present
$envFile = Join-Path $ProjectRoot ".env"
if (Test-Path $envFile) {
    Get-Content $envFile | ForEach-Object {
        $line = $_.Trim()
        if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
            $parts = $line.Split("=", 2)
            $key = $parts[0].Trim()
            $val = $parts[1].Trim()
            [Environment]::SetEnvironmentVariable($key, $val, "Process")
        }
    }
}

$mvn = "C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2025.2.5\plugins\maven\lib\maven3\bin\mvn.cmd"
if ($Build -or -not (Test-Path (Join-Path $ProjectRoot "target\FashionStore.war"))) {
    Write-Host "Building FashionStore.war..." -ForegroundColor Cyan
    & $mvn clean package -DskipTests
    if ($LASTEXITCODE -ne 0) {
        throw "Maven build failed with exit code $LASTEXITCODE"
    }
}

$webapps = Join-Path $TomcatHome "webapps"
if (Test-Path (Join-Path $webapps "ROOT")) {
    Remove-Item -Recurse -Force (Join-Path $webapps "ROOT")
}
Copy-Item -Force (Join-Path $ProjectRoot "target\FashionStore.war") (Join-Path $webapps "ROOT.war")

Write-Host "Starting FashionStore on http://localhost:8080 ..." -ForegroundColor Green
& (Join-Path $TomcatHome "bin\catalina.bat") run
