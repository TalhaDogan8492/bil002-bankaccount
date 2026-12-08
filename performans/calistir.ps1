<#
.SYNOPSIS
  bankaccount-yuk-testi.jmx planini JMeter ile komut satirindan (GUI'siz) calistirir.

.DESCRIPTION
  Sonuclar performans/sonuclar/<hedef>/ altina yazilir:
    sonuclar.jtl     - tum orneklerin CSV kaydi (URL sutunu bilincli olarak kaydedilmez)
    rapor/           - JMeter HTML panosu (rapor/index.html)
    tutarlilik.txt   - eszamanli islemler sonrasi bakiye tutarliligi kontrolu

  Canli serviste token komut satirinda yazilmaz: BIL002_TOKEN ortam degiskeninden okunur,
  yoksa gizli giris olarak sorulur. Token sonuc dosyalarina yazilmaz; calisma sonunda
  dosyalar token icin taranir.

.EXAMPLE
  .\performans\calistir.ps1                     # yerel servis (http://localhost:8080)
  .\performans\calistir.ps1 -Hedef canli        # https://lab.mykucukkara.com/s/<TOKEN>
  .\performans\calistir.ps1 -Kullanici 20 -Sure 30
#>
param(
    [ValidateSet('yerel', 'canli')]
    [string]$Hedef = 'yerel',
    [int]$Kullanici = 50,
    [int]$Sure = 60,
    [int]$Rampa = 10,
    [int]$EszKullanici = 50,
    [int]$EszTekrar = 20,
    [string]$JMeterHome = $env:JMETER_HOME
)

$ErrorActionPreference = 'Stop'
$kok = Split-Path -Parent $MyInvocation.MyCommand.Path
$plan = Join-Path $kok 'bankaccount-yuk-testi.jmx'
$cikti = Join-Path $kok "sonuclar\$Hedef"

if ($JMeterHome) {
    $jmeter = Join-Path $JMeterHome 'bin\jmeter.bat'
} else {
    $komut = Get-Command jmeter.bat -ErrorAction SilentlyContinue
    if (-not $komut) { throw 'JMeter bulunamadi: JMETER_HOME ortam degiskenini ayarlayin veya -JMeterHome verin.' }
    $jmeter = $komut.Source
}
if ($env:JAVA_HOME) { $env:Path = (Join-Path $env:JAVA_HOME 'bin') + ';' + $env:Path }

$token = $null
if ($Hedef -eq 'canli') {
    $token = $env:BIL002_TOKEN
    if (-not $token) {
        $gizli = Read-Host 'Canli servis token' -AsSecureString
        $token = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
            [Runtime.InteropServices.Marshal]::SecureStringToBSTR($gizli))
    }
    if (-not $token) { throw 'Token girilmedi.' }
    $baglanti = @('-Jprotokol=https', '-Jhost=lab.mykucukkara.com', '-Jport=443', "-Jyol=/s/$token")
} else {
    $baglanti = @('-Jprotokol=http', '-Jhost=localhost', '-Jport=8080', '-Jyol=')
}

if (Test-Path $cikti) { Remove-Item -Recurse -Force $cikti }
New-Item -ItemType Directory -Force $cikti | Out-Null
$log = Join-Path $env:TEMP "bil002-jmeter-$Hedef.log"   # log, -J degerlerini icerebilir: depoya girmez

$argumanlar = @(
    '-n', '-t', $plan,
    '-l', (Join-Path $cikti 'sonuclar.jtl'),
    '-e', '-o', (Join-Path $cikti 'rapor'),
    '-j', $log,
    '-Jjmeter.save.saveservice.url=false',
    '-Jjmeter.save.saveservice.output_format=csv',
    "-JsonucDizini=$cikti",
    "-Jkullanici=$Kullanici", "-Jsure=$Sure", "-Jrampa=$Rampa",
    "-JeszKullanici=$EszKullanici", "-JeszTekrar=$EszTekrar"
) + $baglanti

Write-Host "JMeter calisiyor: hedef=$Hedef, $Kullanici kullanici x $Sure sn, eszamanli $EszKullanici x $EszTekrar"
& $jmeter @argumanlar
$kod = $LASTEXITCODE

if ($token) {
    $sizan = Get-ChildItem $cikti -Recurse -File | Select-String -SimpleMatch $token -List
    if ($sizan) {
        Write-Warning "Token su dosyalarda bulundu, commit etmeyin: $($sizan.Path -join ', ')"
    } else {
        Write-Host 'Token kontrolu: sonuc dosyalarinda token yok.'
    }
    $token = $null
}

$tutarlilik = Join-Path $cikti 'tutarlilik.txt'
if (Test-Path $tutarlilik) { Write-Host ''; Get-Content $tutarlilik }
Write-Host "`nHTML rapor: $(Join-Path $cikti 'rapor\index.html')"
exit $kod
