# Monta o app da tela inicial (sem Gradle): recursos, Java, dex, alinhamento e assinatura.
# Uso: .\montar.ps1            gera TelaInicial.apk nesta pasta
#      .\montar.ps1 -Instalar 192.168.0.50   tambem instala no projetor e define como tela inicial
param([string]$Instalar)

$ErrorActionPreference = 'Stop'
$aqui = $PSScriptRoot
$sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
$bt = Join-Path $sdk 'build-tools\34.0.0'
$androidJar = Join-Path $sdk 'platforms\android-30\android.jar'
$jdk = Get-ChildItem 'C:\Program Files\Microsoft' -Filter 'jdk-17*' -Directory | Select-Object -First 1
$env:JAVA_HOME = $jdk.FullName
$env:Path = "$($jdk.FullName)\bin;$env:Path"

function Executar([string]$exe, [string[]]$argumentos) {
  & $exe @argumentos
  if ($LASTEXITCODE -ne 0) { throw "Falhou: $exe" }
}

# As ferramentas do Android nao aceitam acentos no caminho ("Programacao" tem), entao a
# montagem acontece numa pasta sem acentos e so o apk final volta para ca.
$build = Join-Path $env:LOCALAPPDATA 'tela-inicial-build'
if (Test-Path $build) { Remove-Item $build -Recurse -Force -Confirm:$false }
New-Item -ItemType Directory -Force -Path "$build\gen", "$build\classes", "$build\dex" | Out-Null
Copy-Item "$aqui\res" "$build\res" -Recurse
Copy-Item "$aqui\AndroidManifest.xml" "$build\AndroidManifest.xml"

# 1. Recursos e manifesto
Executar "$bt\aapt2.exe" @('compile', '--dir', "$build\res", '-o', "$build\res.zip")
Executar "$bt\aapt2.exe" @('link', '-I', $androidJar, '--manifest', "$build\AndroidManifest.xml",
  '--min-sdk-version', '26', '--target-sdk-version', '30', '--java', "$build\gen",
  '-o', "$build\base.apk", "$build\res.zip")

# 2. Java -> classes
$fontes = @(Get-ChildItem "$aqui\src", "$build\gen" -Recurse -Filter *.java | ForEach-Object { $_.FullName })
Executar 'javac' (@('-nowarn', '-encoding', 'UTF-8', '--release', '8', '-classpath', $androidJar,
  '-d', "$build\classes") + $fontes)

# 3. classes -> dex
$classes = @(Get-ChildItem "$build\classes" -Recurse -Filter *.class | ForEach-Object { $_.FullName })
Executar "$bt\d8.bat" (@('--release', '--min-api', '26', '--lib', $androidJar, '--output', "$build\dex") + $classes)

# 4. Coloca o dex dentro do apk
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open("$build\base.apk", 'Update')
[System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, "$build\dex\classes.dex", 'classes.dex') | Out-Null
$zip.Dispose()

# 5. Alinha e assina (chave propria, criada na primeira vez e guardada em chave\)
Executar "$bt\zipalign.exe" @('-p', '-f', '4', "$build\base.apk", "$build\alinhado.apk")
$chave = Join-Path $aqui 'chave\tela-inicial.jks'
if (-not (Test-Path $chave)) {
  New-Item -ItemType Directory -Force -Path (Split-Path $chave) | Out-Null
  Executar 'keytool' @('-genkeypair', '-keystore', $chave, '-alias', 'tela', '-keyalg', 'RSA', '-keysize', '2048',
    '-validity', '10000', '-storepass', 'android', '-keypass', 'android', '-dname', 'CN=Tela Inicial HY320')
}
Copy-Item $chave "$build\chave.jks"
Executar "$bt\apksigner.bat" @('sign', '--ks', "$build\chave.jks", '--ks-pass', 'pass:android', '--key-pass', 'pass:android',
  '--out', "$build\TelaInicial.apk", "$build\alinhado.apk")
$apk = Join-Path $aqui 'TelaInicial.apk'
Copy-Item "$build\TelaInicial.apk" $apk -Force
Write-Host ("Pronto: {0} ({1:N0} KB)" -f $apk, ((Get-Item $apk).Length / 1KB)) -ForegroundColor Green

if ($Instalar) {
  $adb = Get-ChildItem "$env:LOCALAPPDATA\Microsoft\WinGet\Packages" -Filter adb.exe -Recurse -ErrorAction SilentlyContinue |
    Select-Object -First 1 -ExpandProperty FullName
  $alvo = "${Instalar}:5555"
  & $adb connect $alvo | Out-Null
  $hw = ((& $adb -s $alvo shell getprop ro.hardware) -join '').Trim()
  if ($hw -ne 'sun50iw12p1') { throw "ABORTADO: $alvo nao e o projetor (hardware='$hw')." }
  & $adb -s $alvo install -r $apk
  & $adb -s $alvo shell cmd package compile -m speed com.hy320.telainicial | Out-Null
  # Atalho de imagem pelo botao de configuracao do controle (servico Vigia).
  & $adb -s $alvo shell appops set com.hy320.telainicial GET_USAGE_STATS allow
  & $adb -s $alvo shell appops set com.hy320.telainicial SYSTEM_ALERT_WINDOW allow
  & $adb -s $alvo shell cmd package set-home-activity com.hy320.telainicial/.MainActivity
  & $adb -s $alvo shell input keyevent KEYCODE_HOME
}
