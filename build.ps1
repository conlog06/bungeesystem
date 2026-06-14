# CrafterTeam Plugin Build Script (PowerShell)
# Aufruf: .\build.ps1
# Optional: .\build.ps1 -MvnPath "C:\apache-maven-3.9.15\bin\mvn.cmd"

param(
    [string]$MvnPath = ""
)

# ── Maven finden ──────────────────────────────────────────────────────────────
if ($MvnPath -eq "") {
    # Automatisch suchen
    $candidates = @(
        "C:\apache-maven-3.9.15\bin\mvn.cmd",
        "C:\apache-maven-3.9.9\bin\mvn.cmd",
        "C:\Program Files\apache-maven\bin\mvn.cmd",
        "C:\tools\maven\bin\mvn.cmd"
    )
    foreach ($c in $candidates) {
        if (Test-Path $c) { $MvnPath = $c; break }
    }
    if ($MvnPath -eq "") {
        # Letzter Versuch: PATH
        $found = Get-Command mvn -ErrorAction SilentlyContinue
        if ($found) { $MvnPath = $found.Source }
    }
    if ($MvnPath -eq "") {
        Write-Host "FEHLER: Maven nicht gefunden!" -ForegroundColor Red
        Write-Host "Aufruf mit Pfad: .\build.ps1 -MvnPath 'C:\pfad\zu\maven\bin\mvn.cmd'"
        exit 1
    }
}

Write-Host "Maven: $MvnPath" -ForegroundColor Cyan
Write-Host ""

$Root  = $PSScriptRoot
$Dist  = "$Root\dist"
New-Item -ItemType Directory -Force -Path $Dist | Out-Null

$Builds = @(
    @{ Dir="CrafterBridge";      Pom="pom.xml";          Out="CrafterBridge-Bungee-1.0.0.jar";      Label="CrafterBridge BungeeCord" },
    @{ Dir="CrafterBridge";      Pom="pom-spigot.xml";   Out="CrafterBridge-Spigot-1.0.0.jar";      Label="CrafterBridge Spigot" },
    @{ Dir="CrafterSupport";     Pom="pom-bungee.xml";   Out="CrafterSupport-Bungee-1.0.0.jar";     Label="CrafterSupport BungeeCord" },
    @{ Dir="CrafterSupport";     Pom="pom-spigot.xml";   Out="CrafterSupport-Spigot-1.0.0.jar";     Label="CrafterSupport Spigot" },
    @{ Dir="CrafterClientGuard"; Pom="pom-bungee.xml";   Out="CrafterClientGuard-Bungee-1.0.0.jar"; Label="CrafterClientGuard BungeeCord" },
    @{ Dir="CrafterClientGuard"; Pom="pom-spigot.xml";   Out="CrafterClientGuard-Spigot-1.0.0.jar"; Label="CrafterClientGuard Spigot" },
    @{ Dir="CrafterSocial";      Pom="pom-bungee.xml";   Out="CrafterSocial-Bungee-1.0.0.jar";      Label="CrafterSocial BungeeCord" }
)

$OK   = 0
$Fail = 0

foreach ($b in $Builds) {
    $pluginDir = "$Root\$($b.Dir)"
    $pomFile   = "$pluginDir\$($b.Pom)"

    if (-not (Test-Path $pomFile)) {
        Write-Host "  SKIP: $($b.Label) ($($b.Pom) nicht gefunden)" -ForegroundColor Yellow
        continue
    }

    Write-Host "Building $($b.Label)..." -NoNewline

    $result = & $MvnPath -f $pomFile clean package -q -DskipTests 2>&1
    if ($LASTEXITCODE -eq 0) {
        $jar = "$pluginDir\target\$($b.Out)"
        if (Test-Path $jar) {
            Copy-Item $jar "$Dist\$($b.Out)" -Force
            Write-Host " OK  -> dist\$($b.Out)" -ForegroundColor Green
            $OK++
        } else {
            Write-Host " FEHLER: JAR nicht gefunden: $jar" -ForegroundColor Red
            $Fail++
        }
    } else {
        Write-Host " FEHLER" -ForegroundColor Red
        Write-Host ($result | Out-String) -ForegroundColor DarkRed
        $Fail++
    }
}

Write-Host ""
Write-Host "Fertig: $OK OK, $Fail Fehler — JARs in: $Dist" -ForegroundColor Cyan
