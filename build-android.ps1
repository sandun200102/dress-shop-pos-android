param([string]$SdkPath)
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
if(-not (Test-Path 'android\app\src\main\assets\developer.properties')){throw 'Run configure-developer.ps1 first.'}
if(-not $SdkPath){$SdkPath=$env:ANDROID_HOME}
if(-not $SdkPath){$SdkPath=Join-Path $env:LOCALAPPDATA 'Android\Sdk'}
if(-not (Test-Path (Join-Path $SdkPath 'platforms\android-35\android.jar'))){throw 'Use Android Studio SDK Manager to install Android SDK Platform 35 and Build Tools 35.'}
$env:ANDROID_HOME=$SdkPath
if(-not $env:JAVA_HOME){$jbr=Join-Path $env:ProgramFiles 'Android\Android Studio\jbr';if(Test-Path (Join-Path $jbr 'bin\java.exe')){$env:JAVA_HOME=$jbr}}
if($env:JAVA_HOME){$env:PATH=(Join-Path $env:JAVA_HOME 'bin')+';'+$env:PATH}
$gradleHome=Join-Path $env:LOCALAPPDATA 'AurevixBuildTools'
$gradle=Join-Path $gradleHome 'gradle-8.9\bin\gradle.bat'
if(-not (Test-Path $gradle)){
 New-Item -ItemType Directory -Force $gradleHome|Out-Null
 $zip=Join-Path $gradleHome 'gradle-8.9-bin.zip'
 Invoke-WebRequest -UseBasicParsing 'https://services.gradle.org/distributions/gradle-8.9-bin.zip' -OutFile $zip
 $expected=(Invoke-WebRequest -UseBasicParsing 'https://services.gradle.org/distributions/gradle-8.9-bin.zip.sha256').Content.Trim().ToLowerInvariant()
 if((Get-FileHash $zip -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expected){Remove-Item $zip -Force;throw 'Gradle checksum mismatch.'}
 Expand-Archive $zip $gradleHome -Force
}
Push-Location android
try{& $gradle --no-daemon :app:assembleDebug;if($LASTEXITCODE -ne 0){throw 'Android build failed. See Gradle output.'}}finally{Pop-Location}
$apk='android\app\build\outputs\apk\debug\app-debug.apk'
if(-not (Test-Path $apk)){throw 'APK was not produced.'}
New-Item -ItemType Directory -Force 'release-android'|Out-Null
Copy-Item $apk 'release-android\Aurevix-Fashion-POS-Standalone-debug.apk' -Force
Write-Host 'APK: release-android\Aurevix-Fashion-POS-Standalone-debug.apk'
Write-Host 'This is a debug APK for testing. Sign a release build with your own persistent signing key for client deployment.'
