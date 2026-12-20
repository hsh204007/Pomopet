$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
New-Item -ItemType Directory -Force gradle/wrapper | Out-Null
$base = 'https://raw.githubusercontent.com/gradle/gradle/v8.7.0/'
Invoke-WebRequest ($base + 'gradle/wrapper/gradle-wrapper.jar') -OutFile 'gradle/wrapper/gradle-wrapper.jar'
Invoke-WebRequest ($base + 'gradlew') -OutFile 'gradlew'
Invoke-WebRequest ($base + 'gradlew.bat') -OutFile 'gradlew.bat'
Write-Host 'Done. Open this directory in Android Studio.'
