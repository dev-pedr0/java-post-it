<#
    build-release.ps1  -  Gerador do executavel "Post It"

    Pipeline (tudo automatico):
      1) Maven    -> monta o fat JAR (target/post-it-1.0-SNAPSHOT.jar)
      2) jlink    -> monta uma JRE reduzida (pasta "jre21")
      3) Launch4j -> embrulha o JAR num PostIt.exe (usa launch4jc.exe em modo console)

    Requisitos (fora do codigo):
      - JDK 21+ no PATH / JAVA_HOME  (traz o jlink)
      - Apache Maven no PATH
      - Launch4j instalado (padrao: C:\Program Files (x86)\Launch4j)

    Uso:
      powershell -ExecutionPolicy Bypass -File .\packaging\build-release.ps1
      powershell -ExecutionPolicy Bypass -File .\packaging\build-release.ps1 -OutputDir "C:\User\Desktop\distribuicao"
#>

[CmdletBinding()]
param(
    [string]$AppName      = 'PostIt',
    [string]$RuntimeName  = 'jre21',
    [string]$OutputDir,
    [string]$JdkHome      = $env:JAVA_HOME,
    [string]$Launch4jHome,
    [int]$MinJreVersion   = 21
)

$ErrorActionPreference = 'Stop'

$scriptDir   = Split-Path -Parent $MyInvocation.MyCommand.Path
$projectRoot = (Resolve-Path (Join-Path $scriptDir '..')).Path
if ([string]::IsNullOrWhiteSpace($OutputDir))    { $OutputDir    = Join-Path $projectRoot 'produto\Post It' }
if ([string]::IsNullOrWhiteSpace($Launch4jHome)) { $Launch4jHome = Join-Path ${env:ProgramFiles(x86)} 'Launch4j' }
Set-Location $projectRoot

function Write-Step($msg) { Write-Host "`n=== $msg ===" -ForegroundColor Cyan }

# Modulos que a aplicacao (JavaFX + Jackson) precisa em tempo de execucao.
# JavaFX vem embutido no fat JAR, entao a JRE so precisa dos modulos do JDK.
$jlinkModules = @(
    'java.base', 'java.datatransfer', 'java.desktop', 'java.logging', 'java.naming',
    'java.prefs', 'java.scripting', 'java.sql', 'java.xml', 'java.transaction.xa',
    'java.security.jgss', 'java.net.http', 'jdk.charsets', 'jdk.crypto.ec',
    'jdk.localedata', 'jdk.unsupported', 'jdk.unsupported.desktop'
) -join ','

# ---------------------------------------------------------------------------
Write-Step 'Verificando ferramentas'
if ([string]::IsNullOrWhiteSpace($JdkHome)) { throw 'JAVA_HOME nao definido e -JdkHome nao informado.' }
$jlinkExe = Join-Path $JdkHome 'bin\jlink.exe'
if (-not (Test-Path $jlinkExe))                { throw "jlink.exe nao encontrado em: $jlinkExe" }
$launch4jc = Join-Path $Launch4jHome 'launch4jc.exe'
if (-not (Test-Path $launch4jc))               { throw "launch4jc.exe nao encontrado em: $launch4jc" }
Write-Host "JDK        : $JdkHome"
Write-Host "Launch4j   : $Launch4jHome"
Write-Host "Saida      : $OutputDir"

# ---------------------------------------------------------------------------
Write-Step '1/3  Compilando o fat JAR (mvn clean package)'
& mvn -q -DskipTests clean package
if ($LASTEXITCODE -ne 0) { throw 'Falha no build do Maven.' }

$jar = Get-ChildItem (Join-Path $projectRoot 'target') -Filter '*.jar' |
       Where-Object { $_.Name -notmatch '(-sources|-javadoc)\.jar$' } |
       Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $jar) { throw 'Nenhum JAR encontrado em target\.' }
Write-Host "JAR gerado : $($jar.Name)  ($([math]::Round($jar.Length/1MB,1)) MB)"

# ---------------------------------------------------------------------------
Write-Step "2/3  Gerando a JRE reduzida (jlink -> $RuntimeName)"
$runtimeOut = Join-Path $OutputDir $RuntimeName
if (Test-Path $runtimeOut) { Remove-Item -LiteralPath $runtimeOut -Recurse -Force }
New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null

& $jlinkExe --add-modules $jlinkModules `
    --strip-debug --no-header-files --no-man-pages --compress=zip-6 `
    --output $runtimeOut
if ($LASTEXITCODE -ne 0) { throw 'Falha ao gerar a JRE com jlink.' }
Write-Host "JRE gerada  : $runtimeOut"

# ---------------------------------------------------------------------------
Write-Step '3/3  Gerando o executavel com o Launch4j'
Copy-Item -LiteralPath $jar.FullName -Destination (Join-Path $OutputDir $jar.Name) -Force

$ico     = Join-Path $scriptDir 'stickynote.ico'
$distJar = Join-Path $OutputDir $jar.Name
$exePath = Join-Path $OutputDir "$AppName.exe"
$cfgPath = Join-Path $OutputDir 'config.xml'

$config = @"
<?xml version="1.0" encoding="UTF-8"?>
<launch4jConfig>
  <dontWrapJar>false</dontWrapJar>
  <headerType>gui</headerType>
  <jar>$distJar</jar>
  <outfile>$exePath</outfile>
  <errTitle></errTitle>
  <cmdLine></cmdLine>
  <chdir>.</chdir>
  <priority>normal</priority>
  <downloadUrl></downloadUrl>
  <supportUrl></supportUrl>
  <stayAlive>true</stayAlive>
  <restartOnCrash>false</restartOnCrash>
  <manifest></manifest>
  <icon>$ico</icon>
  <jre>
    <path>$RuntimeName</path>
    <requiresJdk>false</requiresJdk>
    <requires64Bit>true</requires64Bit>
    <minVersion>$MinJreVersion</minVersion>
    <maxVersion></maxVersion>
    <opt>--enable-native-access=ALL-UNNAMED</opt>
  </jre>
</launch4jConfig>
"@
Set-Content -LiteralPath $cfgPath -Value $config -Encoding UTF8

$savedEap = $ErrorActionPreference
$ErrorActionPreference = 'Continue'
& $launch4jc $cfgPath *> $null
$launch4jExit = $LASTEXITCODE
$ErrorActionPreference = $savedEap
if ($launch4jExit -ne 0 -or -not (Test-Path $exePath)) { throw 'Falha ao gerar o executavel com o Launch4j.' }
Write-Host "EXE gerado  : $exePath"

# Copia o tutorial para o pacote final
$tutorial = Join-Path $scriptDir 'tutorial.txt'
if (Test-Path $tutorial) { Copy-Item -LiteralPath $tutorial -Destination (Join-Path $OutputDir 'tutorial.txt') -Force }

Write-Step 'Concluido!'
Write-Host "Pacote final:" -ForegroundColor Green
Get-ChildItem -LiteralPath $OutputDir | Select-Object Name, @{N='Tamanho';E={ if ($_.PSIsContainer) { '<pasta>' } else { "$([math]::Round($_.Length/1MB,2)) MB" } }} | Format-Table -AutoSize
