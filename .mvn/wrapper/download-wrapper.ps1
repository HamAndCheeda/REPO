param(
    [string]$JarUrl = 'https://repo1.maven.org/maven2/org/apache/maven/wrapper/maven-wrapper/0.5.6/maven-wrapper-0.5.6.jar'
)

$destDir = Join-Path $PSScriptRoot ''
$dest = Join-Path $destDir 'maven-wrapper.jar'

if (Test-Path $dest) {
    Write-Host "maven-wrapper.jar already exists at $dest"
    exit 0
}

Write-Host "Downloading maven-wrapper.jar from $JarUrl ..."
try {
    Invoke-WebRequest -Uri $JarUrl -OutFile $dest -UseBasicParsing -ErrorAction Stop
    Write-Host "Downloaded to $dest"
} catch {
    Write-Error "Failed to download maven-wrapper.jar: $_"
    exit 1
}
