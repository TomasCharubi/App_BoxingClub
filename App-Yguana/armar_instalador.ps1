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

# 1. Localizar herramientas del JDK (javac, jar, jpackage)
$javacCmd = Get-Command javac.exe -ErrorAction SilentlyContinue
if (-not $javacCmd) {
    throw "No se encontro javac.exe en el PATH. Verifica que JDK 17+ este instalado."
}
$jdkBin   = Split-Path -Parent $javacCmd.Source
$jarExe   = Join-Path $jdkBin "jar.exe"
$jpackExe = Join-Path $jdkBin "jpackage.exe"

# 2. Clean & Build completo de las fuentes Java
Write-Host "`n[1/4] Compilando codigo fuente Java desde cero (Clean & Build)..." -ForegroundColor Cyan
$cleanClasses = Join-Path $appDir "build\clean_jar_classes"
if (Test-Path $cleanClasses) {
    Remove-Item $cleanClasses -Recurse -Force
}
New-Item -ItemType Directory $cleanClasses -Force | Out-Null

$javaFiles = Get-ChildItem (Join-Path $appDir "src") -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }
$cpLibs    = (Join-Path $appDir "lib\*")
& $javacCmd.Source -encoding UTF-8 -proc:none -d $cleanClasses -cp $cpLibs $javaFiles
if ($LASTEXITCODE -ne 0) {
    throw "Error al compilar el codigo fuente Java."
}

# Copiar imagenes oficiales y configuracion de nube (si existe)
$destImagenes = Join-Path $cleanClasses "Imagenes"
New-Item -ItemType Directory $destImagenes -Force | Out-Null
Copy-Item (Join-Path $appDir "src\Imagenes\*") $destImagenes -Force

$cloudProps = Join-Path $appDir "yguana_cloud.properties"
if (Test-Path $cloudProps) {
    Copy-Item $cloudProps (Join-Path $cleanClasses "yguana_cloud.properties") -Force
}

# Sincronizar tambien las carpetas del IDE (target/classes, out, build/classes, bin)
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

# Copiar unicamente las librerias necesarias de ejecucion (sin ProGuard ni JUnit)
foreach ($libName in @("flatlaf-3.6.jar", "jl1.0.1.jar", "sqlite-jdbc.jar", "mysql-connector-j-9.3.0.jar")) {
    Copy-Item (Join-Path $appDir "lib\$libName") (Join-Path $stagingDir "lib\$libName") -Force
}
if (Test-Path $cloudProps) {
    Copy-Item $cloudProps (Join-Path $stagingDir "yguana_cloud.properties") -Force
}

# 4. Generar o actualizar la imagen nativa de aplicacion (YguanaBoxingClub.exe + runtime)
$distRoot   = Join-Path $appDir "build_installer"
$bundleDir  = Join-Path $distRoot "YguanaBoxingClub"
$bundleExe  = Join-Path $bundleDir "YguanaBoxingClub.exe"
$iconFile   = Join-Path $appDir "yguana_icono.ico"

if ($RebuildRuntime -or -not (Test-Path $bundleExe)) {
    Write-Host "[3/4] Generando ejecutable nativo YguanaBoxingClub.exe y runtime Java integrado (jpackage)..." -ForegroundColor Cyan
    if (Test-Path $bundleDir) {
        Remove-Item $bundleDir -Recurse -Force
    }
    New-Item -ItemType Directory $distRoot -Force | Out-Null
    & attrib -R $distRoot 2>$null

    $tempJpack = Join-Path $appDir ("build\jpack_tmp_" + [guid]::NewGuid().ToString("N").Substring(0, 8))

    $modulos = "java.base,java.datatransfer,java.desktop,java.logging,java.management,java.naming,java.prefs,java.scripting,java.sql,java.sql.rowset,java.transaction.xa,java.xml,jdk.charsets,jdk.crypto.cryptoki,jdk.crypto.ec,jdk.crypto.mscapi,jdk.localedata,jdk.unsupported,jdk.unsupported.desktop"

    try {
        & $jpackExe `
            --type app-image `
            --dest $distRoot `
            --temp $tempJpack `
            --name "YguanaBoxingClub" `
            --input $stagingDir `
            --main-jar "YguanaBoxingClub.jar" `
            --main-class "Run.Clase_principal" `
            --icon $iconFile `
            --app-version "1.0" `
            --vendor "Yguana Boxing Club" `
            --java-options "-Dsun.java2d.d3d=false" `
            --add-modules $modulos
        if ($LASTEXITCODE -ne 0) {
            throw "Error al ejecutar jpackage."
        }
    } finally {
        if (Test-Path $tempJpack) {
            Remove-Item $tempJpack -Recurse -Force -ErrorAction SilentlyContinue
        }
    }
} else {
    Write-Host "[3/4] Actualizando JAR, librerias y configuracion de nube en YguanaBoxingClub\app..." -ForegroundColor Cyan
    $appSubDir = Join-Path $bundleDir "app"
    New-Item -ItemType Directory (Join-Path $appSubDir "lib") -Force | Out-Null
    Copy-Item $jarFile (Join-Path $appSubDir "YguanaBoxingClub.jar") -Force
    Copy-Item (Join-Path $stagingDir "lib\*") (Join-Path $appSubDir "lib\") -Force
    if (Test-Path $cloudProps) {
        Copy-Item $cloudProps (Join-Path $appSubDir "yguana_cloud.properties") -Force
    }
}

# Asegurar que YguanaBoxingClub.cfg declare explicitamente las 4 librerias en app.classpath
$cfgFile = Join-Path $bundleDir "app\YguanaBoxingClub.cfg"
if (Test-Path $cfgFile) {
    $cfgTxt = [System.IO.File]::ReadAllText($cfgFile)
    foreach ($libRel in @('lib\flatlaf-3.6.jar', 'lib\jl1.0.1.jar', 'lib\sqlite-jdbc.jar', 'lib\mysql-connector-j-9.3.0.jar')) {
        $entry = "app.classpath=`$APPDIR\$libRel"
        if ($cfgTxt -notlike "*$libRel*") {
            $cfgTxt = $cfgTxt -replace "(app\.mainclass=)", "$entry`r`n`$1"
        }
    }
    [System.IO.File]::WriteAllText($cfgFile, $cfgTxt, [System.Text.UTF8Encoding]::new($false))
}

# 5. Compilar el instalador final (.exe) con Inno Setup si esta instalado
if (-not $SkipInnoSetup) {
    $isccCandidatos = @(
        "$env:LOCALAPPDATA\Programs\Inno Setup 6\ISCC.exe",
        "${env:ProgramFiles(x86)}\Inno Setup 6\ISCC.exe",
        "$env:ProgramFiles\Inno Setup 6\ISCC.exe"
    )
    $iscc = $isccCandidatos | Where-Object { Test-Path $_ } | Select-Object -First 1

    if ($iscc) {
        Write-Host "[4/4] Compilando instalador final con Inno Setup..." -ForegroundColor Cyan
        $issFile = Join-Path $appDir "installer.iss"
        & $iscc $issFile
        if ($LASTEXITCODE -ne 0) {
            throw "Error al compilar installer.iss con Inno Setup."
        }
        $outExe = Join-Path $appDir "Instalador\Instalar_Yguana_Boxing_Club.exe"
        $tamMb  = [math]::Round((Get-Item $outExe).Length / 1MB, 2)
        Write-Host "`n==========================================================" -ForegroundColor Green
        Write-Host " [LISTO] INSTALADOR GENERADO CON EXITO ($tamMb MB):" -ForegroundColor Green
        Write-Host " $outExe" -ForegroundColor Yellow
        Write-Host "==========================================================" -ForegroundColor Green
    } else {
        Write-Host "[4/4] Carpeta lista en build_installer\YguanaBoxingClub. Abri App-Yguana\installer.iss en Inno Setup y pulsa Compile." -ForegroundColor Yellow
    }
}
