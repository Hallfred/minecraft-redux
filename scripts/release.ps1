$ErrorActionPreference = 'Stop'
Push-Location (Split-Path -Parent $PSScriptRoot)
try {
    & .\gradlew.bat runDatagen
    if ($LASTEXITCODE -ne 0) { throw 'Data generation failed' }
    & .\gradlew.bat build
    if ($LASTEXITCODE -ne 0) { throw 'Release build failed' }
} finally {
    Pop-Location
}
