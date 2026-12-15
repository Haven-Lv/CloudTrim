$ErrorActionPreference="Stop"
Set-Location $PSScriptRoot
$bt="$env:ANDROID_HOME/build-tools/37.0.0"
$android="$env:ANDROID_HOME/platforms/android-37.0/android.jar"
$api=$env:XPOSED_API_JAR
if(!$api){$api=(Get-ChildItem "$env:USERPROFILE/.gradle/caches/modules-2/files-2.1/de.robv.android.xposed/api/82/*/api-82.jar" | Select-Object -First 1).FullName}
if(!(Test-Path $api)){throw "Set XPOSED_API_JAR to the Xposed API 82 jar"}
function Invoke-BuildStep($exe){ & $exe @args; if($LASTEXITCODE -ne 0){throw "$exe failed"} }
$classes="build/classes-"+[guid]::NewGuid().ToString("N")
New-Item -ItemType Directory -Force build,$classes | Out-Null
Invoke-BuildStep "$bt/aapt2.exe" compile --dir res -o build/res.zip
Invoke-BuildStep "$bt/aapt2.exe" link -I $android --manifest AndroidManifest.xml -A assets -o build/base.apk build/res.zip
Invoke-BuildStep javac -encoding UTF-8 --release 8 -classpath "$android;$api" -d $classes (Get-ChildItem src/*.java).FullName
Invoke-BuildStep jar cf build/code.jar -C $classes .
Invoke-BuildStep "$bt/d8.bat" --lib $android --classpath $api --min-api 34 --output build build/code.jar
Invoke-BuildStep jar uf build/base.apk -C build classes.dex
Invoke-BuildStep "$bt/zipalign.exe" -f 4 build/base.apk build/aligned.apk
if(!$env:CLOUDTRIM_PASS){throw "Set CLOUDTRIM_PASS for your signing key"}
if(!(Test-Path build/local.p12)){Invoke-BuildStep keytool -genkeypair -keystore build/local.p12 '-storepass:env' CLOUDTRIM_PASS -alias cloudtrim -keyalg RSA -keysize 3072 -validity 10000 -dname CN=CloudTrim}
Invoke-BuildStep "$bt/apksigner.bat" sign --ks build/local.p12 --ks-pass env:CLOUDTRIM_PASS --out build/CloudTrim.apk build/aligned.apk
Invoke-BuildStep "$bt/apksigner.bat" verify --verbose build/CloudTrim.apk


