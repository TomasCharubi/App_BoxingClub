param(
    [switch]$RebuildRuntime,
    [switch]$SkipInnoSetup
)

$ErrorActionPreference = "Stop"
$rootDir = Split-Path -Parent $PSScriptRoot
$appDir  = $PSScriptRoot

Write-Host "==========================================================" -ForegroundColor Green
Write-Host "   ARMANDO SISTEMA E INSTALADOR - YGUANA BOXING CLUB      " -ForegroundColor Green
Write-Host "==========================================================" -ForegroundColor Green

# 1. Localizar herramientas del JDK (javac, jar) y compilador nativo Windows x86 (csc.exe)
$javacCmd = Get-Command javac.exe -ErrorAction SilentlyContinue
if (-not $javacCmd) {
    throw "No se encontro javac.exe en el PATH. Verifica que JDK 17+ este instalado."
}
$jdkBin = Split-Path -Parent $javacCmd.Source
$jarExe = Join-Path $jdkBin "jar.exe"
$cscExe = "C:\Windows\Microsoft.NET\Framework\v4.0.30319\csc.exe"
if (-not (Test-Path $cscExe)) {
    throw "No se encontro csc.exe en .NET Framework 4."
}

# 2. Clean & Build completo en Java 17 (compatible con runtime 32 bits y 64 bits)
Write-Host "`n[1/4] Compilando codigo fuente Java 17 desde cero (Clean & Build)..." -ForegroundColor Cyan
$cleanClasses = Join-Path $appDir "build\clean_jar_classes"
if (Test-Path $cleanClasses) {
    Remove-Item $cleanClasses -Recurse -Force
}
New-Item -ItemType Directory $cleanClasses -Force | Out-Null

$javaFiles = Get-ChildItem (Join-Path $appDir "src") -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }
$cpLibs    = (Join-Path $appDir "lib\*")
& $javacCmd.Source --release 17 -encoding UTF-8 -proc:none -d $cleanClasses -cp $cpLibs $javaFiles
if ($LASTEXITCODE -ne 0) {
    throw "Error al compilar el codigo fuente Java."
}

$destImagenes = Join-Path $cleanClasses "Imagenes"
New-Item -ItemType Directory $destImagenes -Force | Out-Null
Copy-Item (Join-Path $appDir "src\Imagenes\*") $destImagenes -Force

$cloudProps = Join-Path $appDir "yguana_cloud.properties"
if (Test-Path $cloudProps) {
    Copy-Item $cloudProps (Join-Path $cleanClasses "yguana_cloud.properties") -Force
}

foreach ($ideOut in @(
    (Join-Path $rootDir "target\classes"),
    (Join-Path $appDir  "out"),
    (Join-Path $appDir  "build\classes"),
    (Join-Path $appDir  "bin")
)) {
    if (Test-Path $ideOut) {
        Copy-Item "$cleanClasses\*" $ideOut -Recurse -Force
    }
}

# 3. Empaquetar YguanaBoxingClub.jar limpio
Write-Host "[2/4] Empaquetando YguanaBoxingClub.jar..." -ForegroundColor Cyan
$stagingDir = Join-Path $appDir "build\jpackage_input"
if (Test-Path $stagingDir) {
    Remove-Item $stagingDir -Recurse -Force
}
New-Item -ItemType Directory (Join-Path $stagingDir "lib") -Force | Out-Null

$jarFile  = Join-Path $stagingDir "YguanaBoxingClub.jar"
$manifest = Join-Path $appDir "META-INF\MANIFEST.MF"
& $jarExe cfm $jarFile $manifest -C $cleanClasses .
if ($LASTEXITCODE -ne 0) {
    throw "Error al crear YguanaBoxingClub.jar."
}

foreach ($libName in @("flatlaf-3.6.jar", "jl1.0.1.jar", "sqlite-jdbc.jar", "mysql-connector-j-9.3.0.jar")) {
    Copy-Item (Join-Path $appDir "lib\$libName") (Join-Path $stagingDir "lib\$libName") -Force
}
if (Test-Path $cloudProps) {
    Copy-Item $cloudProps (Join-Path $stagingDir "yguana_cloud.properties") -Force
}

# 4. Armar paquete universal (32 bits y 64 bits) con JRE 17 x86 integrado
$distRoot   = Join-Path $appDir "build_installer"
$bundleDir  = Join-Path $distRoot "YguanaBoxingClub"
$appSubDir  = Join-Path $bundleDir "app"
$runtimeDir = Join-Path $bundleDir "runtime"
$bundleExe  = Join-Path $bundleDir "YguanaBoxingClub.exe"
$iconFile   = Join-Path $appDir "yguana_icono.ico"
$jre32Dir = Join-Path $appDir "build\jre17_x86"
if (-not (Test-Path (Join-Path $jre32Dir "bin\javaw.exe"))) {
    $altJre = Get-ChildItem (Join-Path $appDir "build") -Directory -Filter "jdk-17*" -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($altJre -and (Test-Path (Join-Path $altJre.FullName "bin\javaw.exe"))) {
        $jre32Dir = $altJre.FullName
    }
}

Write-Host "[3/4] Generando lanzador universal YguanaBoxingClub.exe + JRE 17 (32/64 bits)..." -ForegroundColor Cyan
if ($RebuildRuntime -or -not (Test-Path (Join-Path $runtimeDir "bin\javaw.exe"))) {
    if (-not (Test-Path (Join-Path $jre32Dir "bin\javaw.exe"))) {
        throw "Falta el runtime 32 bits en App-Yguana\build\jre17_x86."
    }
    New-Item -ItemType Directory $runtimeDir -Force | Out-Null
    robocopy $jre32Dir $runtimeDir /MIR /NFL /NDL /NJH /NJS /NC /NS /NP | Out-Null
    if ($LASTEXITCODE -gt 7) {
        throw "Error copiando runtime Java 17 x86 (robocopy exit $LASTEXITCODE)."
    }
}

New-Item -ItemType Directory (Join-Path $appSubDir "lib") -Force | Out-Null
Copy-Item $jarFile (Join-Path $appSubDir "YguanaBoxingClub.jar") -Force
Copy-Item (Join-Path $stagingDir "lib\*") (Join-Path $appSubDir "lib\") -Force
if (Test-Path $cloudProps) {
    Copy-Item $cloudProps (Join-Path $appSubDir "yguana_cloud.properties") -Force
}

$launcherCs = Join-Path $appDir "launcher\YguanaLauncher.cs"
if (Test-Path $bundleExe) {
    & attrib -R $bundleExe 2>$null
    Remove-Item $bundleExe -Force -ErrorAction SilentlyContinue
}
& $cscExe /nologo /target:winexe /platform:x86 /optimize+ "/win32icon:$iconFile" "/out:$bundleExe" /r:System.Windows.Forms.dll $launcherCs
if ($LASTEXITCODE -ne 0) {
    throw "Error al compilar lanzador YguanaBoxingClub.exe."
}

# 5. Compilar el instalador final (.exe) con Inno Setup
if (-not $SkipInnoSetup) {
    $isccCandidatos = @(
        "$env:LOCALAPPDATA\Programs\Inno Setup 6\ISCC.exe",
        "${env:ProgramFiles(x86)}\Inno Setup 6\ISCC.exe",
        "$env:ProgramFiles\Inno Setup 6\ISCC.exe"
    )
    $iscc = $isccCandidatos | Where-Object { Test-Path $_ } | Select-Object -First 1

    if ($iscc) {
        Write-Host "[4/4] Compilando instalador universal con Inno Setup..." -ForegroundColor Cyan
        $issFile = Join-Path $appDir "installer.iss"
        & $iscc $issFile
        if ($LASTEXITCODE -ne 0) {
            throw "Error al compilar installer.iss con Inno Setup."
        }
        $outExe = Join-Path $appDir "Instalador\Instalar_Yguana_Boxing_Club.exe"
        $tamMb  = [math]::Round((Get-Item $outExe).Length / 1MB, 2)
        Write-Host "`n==========================================================" -ForegroundColor Green
        Write-Host " [LISTO] INSTALADOR UNIVERSAL GENERADO ($tamMb MB):" -ForegroundColor Green
        Write-Host " $outExe" -ForegroundColor Yellow
        Write-Host "==========================================================" -ForegroundColor Green
    } else {
        Write-Host "[4/4] Carpeta lista en build_installer\YguanaBoxingClub. Abri App-Yguana\installer.iss en Inno Setup y pulsa Compile." -ForegroundColor Yellow
    }
}
