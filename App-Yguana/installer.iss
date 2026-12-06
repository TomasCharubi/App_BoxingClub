[Setup]
; Información oficial de Yguana Boxing Club
AppName=Yguana Boxing Club
AppVersion=1.0
AppPublisher=Yguana Boxing Club
AppCopyright=Copyright (C) 2026 Yguana Boxing Club

; Directorio de instalación por defecto (Archivos de Programa)
DefaultDirName={autopf}\YguanaBoxingClub
DefaultGroupName=Yguana Boxing Club

; Archivo de salida del instalador (.exe listo para llevar a otra PC)
OutputDir=.\Instalador
OutputBaseFilename=Instalar_Yguana_Boxing_Club

; Compatible con Windows de 32 bits y 64 bits (Windows 10 / LTSC 2021 / 11)
Compression=lzma2/ultra64
SolidCompression=yes
ArchitecturesAllowed=x86compatible x64compatible

; Funciona incluso en PCs sin permisos de Administrador (LTSC/oficina)
PrivilegesRequired=lowest
PrivilegesRequiredOverridesAllowed=dialog

; Ícono oficial de Yguana Boxing Club
SetupIconFile=yguana_icono.ico
UninstallDisplayIcon={app}\YguanaBoxingClub.exe

; Imágenes laterales del asistente de instalación
WizardImageFile=wizard_large.bmp
WizardSmallImageFile=wizard_small.bmp

[Languages]
Name: "spanish"; MessagesFile: "compiler:Languages\Spanish.isl"

[Messages]
WelcomeLabel1=Bienvenido a la instalación de [name]
WelcomeLabel2=Este asistente instalará el sistema de gestión de [name] en esta computadora.%n%nAl abrirse por primera vez con conexión a internet, descargará automáticamente los socios, pagos y configuración desde la nube.
FinishedHeadingLabel=Instalación de [name] completada

[Tasks]
Name: "desktopicon"; Description: "Crear un acceso directo en el escritorio"; GroupDescription: "Accesos directos:"

[Files]
; Copiar el ejecutable nativo, librerías, credenciales de nube y el runtime Java integrado
Source: "build_installer\YguanaBoxingClub\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs
Source: "yguana_icono.ico"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
; Acceso directo en el Menú Inicio y Escritorio
Name: "{group}\Yguana Boxing Club"; Filename: "{app}\YguanaBoxingClub.exe"; IconFilename: "{app}\yguana_icono.ico"
Name: "{group}\Desinstalar Yguana Boxing Club"; Filename: "{uninstallexe}"
Name: "{autodesktop}\Yguana Boxing Club"; Filename: "{app}\YguanaBoxingClub.exe"; IconFilename: "{app}\yguana_icono.ico"; Tasks: desktopicon

[Run]
Filename: "{app}\YguanaBoxingClub.exe"; Description: "Ejecutar Yguana Boxing Club ahora"; Flags: nowait postinstall skipifsilent
