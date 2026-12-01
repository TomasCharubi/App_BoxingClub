[Setup]
; Información básica de la aplicación
AppName=App Polideportivo
AppVersion=1.0
AppPublisher=Tomás
AppCopyright=Copyright (C) 2026

; Directorio de instalación por defecto (Archivos de Programa)
DefaultDirName={autopf}\AppPolideportivo
DefaultGroupName=App Polideportivo

; Archivo de salida del instalador (el .exe que se enviará al cliente)
OutputDir=.\Instalador
OutputBaseFilename=Instalar_App_Polideportivo

; Opciones de compresión para reducir el tamaño del instalador
Compression=lzma2/ultra64
SolidCompression=yes
ArchitecturesAllowed=x64
ArchitecturesInstallIn64BitMode=x64

; Privilegios requeridos para instalar en Archivos de Programa
PrivilegesRequired=admin

; Icono del instalador (el que ves en el archivo .exe final)
SetupIconFile=..\1778627240507.ico

; Imágenes visuales del instalador (estilo neón polideportivo)
WizardImageFile=wizard_large.bmp
WizardSmallImageFile=wizard_small.bmp

[Languages]
Name: "spanish"; MessagesFile: "compiler:Languages\Spanish.isl"

[Messages]
WelcomeLabel1=Bienvenido a la instalación de [name]
WelcomeLabel2=Este programa instalará [name/ver] en su sistema.%n%nSe recomienda cerrar todas las demás aplicaciones antes de continuar.
FinishedHeadingLabel=Instalación de [name] completada

[Tasks]
Name: "desktopicon"; Description: "Crear un acceso directo en el escritorio"; GroupDescription: "Accesos directos:"

[Files]
; Copiar el ejecutable principal y la carpeta app y runtime (que contiene el JDK/JRE)
Source: "build_installer\AppPolideportivo\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs
; Copiar el ícono para la aplicación
Source: "..\1778627240507.ico"; DestDir: "{app}"; Flags: ignoreversion
[Icons]
; Acceso directo en el menú inicio
Name: "{group}\App Polideportivo"; Filename: "{app}\AppPolideportivo.exe"; IconFilename: "{app}\1778627240507.ico"
Name: "{group}\Desinstalar App Polideportivo"; Filename: "{uninstallexe}"
; Acceso directo en el escritorio
Name: "{autodesktop}\App Polideportivo"; Filename: "{app}\AppPolideportivo.exe"; IconFilename: "{app}\1778627240507.ico"; Tasks: desktopicon

[Run]
; Opcional: ejecutar la aplicación inmediatamente después de instalarla
Filename: "{app}\AppPolideportivo.exe"; Description: "Ejecutar App Polideportivo ahora"; Flags: nowait postinstall skipifsilent

[Registry]
; Eliminar el estado de activación al desinstalar para que vuelva a pedir la clave al reinstalar
Root: HKCU; Subkey: "Software\JavaSoft\Prefs\/Polideportivo/App"; Flags: uninsdeletekey dontcreatekey
