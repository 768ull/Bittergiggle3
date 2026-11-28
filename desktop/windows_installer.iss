#define AppSource GetEnv("APP_SOURCE")

[Setup]
AppId={{8F8F26C1-3EF2-4BA1-A01C-F0B700B6D7E3}
AppName=Bittergiggle for the Windows
AppVersion=2.0.0
AppPublisher=Bittergiggle
DefaultDirName={localappdata}\Programs\Bittergiggle for the Windows
DefaultGroupName=Bittergiggle for the Windows
DisableProgramGroupPage=yes
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
MinVersion=10.0
PrivilegesRequired=lowest
OutputDir=..\dist-packages\windows
OutputBaseFilename=Bittergiggle-for-the-Windows-Setup
SetupIconFile={#AppSource}\_internal\assets\Bittergiggle.ico
UninstallDisplayIcon={app}\Bittergiggle.exe
Compression=lzma2
SolidCompression=yes
WizardStyle=modern

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "Create a desktop shortcut"; GroupDescription: "Additional shortcuts:"; Flags: unchecked

[Files]
Source: "{#AppSource}\Bittergiggle.exe"; DestDir: "{app}"; Flags: ignoreversion
Source: "{#AppSource}\_internal\*"; DestDir: "{app}\_internal"; Excludes: "base_library.zip"; Flags: ignoreversion recursesubdirs createallsubdirs
Source: "{#AppSource}\_internal\base_library.zip"; DestDir: "{app}\_internal"; Flags: ignoreversion

[Icons]
Name: "{autoprograms}\Bittergiggle for the Windows"; Filename: "{app}\Bittergiggle.exe"; WorkingDir: "{app}"
Name: "{autodesktop}\Bittergiggle for the Windows"; Filename: "{app}\Bittergiggle.exe"; WorkingDir: "{app}"; Tasks: desktopicon

[Run]
Filename: "{app}\Bittergiggle.exe"; Description: "Launch Bittergiggle for the Windows"; Flags: postinstall nowait skipifsilent
