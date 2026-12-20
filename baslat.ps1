# ODG: tek tıkla kurulum ve çalıştırma (Windows)
# 1) Java ve PostgreSQL'i kontrol eder  2) odg_db veritabanını oluşturur
# 3) şemayı ve demo verilerini yükler    4) uygulamayı başlatıp tarayıcıyı açar
# Şifre hiçbir dosyaya yazılmaz; sadece bu pencere açıkken bellekte durur.
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
try { [Console]::OutputEncoding = [Text.Encoding]::UTF8 } catch {}

function Dur([string]$mesaj) {
    Write-Host ""
    Write-Host $mesaj -ForegroundColor Red
    Read-Host "Kapatmak için Enter'a basın" | Out-Null
    exit 1
}
function Sor([string]$soru, [string]$varsayilan) {
    $c = Read-Host "$soru [$varsayilan]"
    if ([string]::IsNullOrWhiteSpace($c)) { $varsayilan } else { $c.Trim() }
}

Write-Host "ODG - Öğrenci-Danışman Görüşme ve Proje Takip Sistemi" -ForegroundColor Cyan
Write-Host "Kurulum: veritabanı + demo verileri + uygulama"
Write-Host ""

# 1. Java 21
$java = Get-Command java -ErrorAction SilentlyContinue
if (-not $java) { Dur "Java bulunamadı. Java 21 (JDK) kurun: https://adoptium.net  - sonra bu dosyayı tekrar çalıştırın." }
$surum = (& cmd /c "java -version 2>&1" | Select-Object -First 1)
if ($surum -match '"(\d+)') { if ([int]$Matches[1] -lt 21) { Dur "Java 21 veya üstü gerekli, bulunan: $surum  - https://adoptium.net" } }
Write-Host "Java: $surum" -ForegroundColor Green

# 2. PostgreSQL (psql)
$psql = $env:ODG_PSQL
if (-not $psql) { $k = Get-Command psql -ErrorAction SilentlyContinue; if ($k) { $psql = $k.Source } }
if (-not $psql) {
    $aday = Get-ChildItem "$env:ProgramFiles\PostgreSQL\*\bin\psql.exe" -ErrorAction SilentlyContinue |
            Sort-Object { [int]($_.Directory.Parent.Name -replace '\D', '') } -Descending | Select-Object -First 1
    if ($aday) { $psql = $aday.FullName }
}
if (-not $psql) { Dur "PostgreSQL bulunamadı. PostgreSQL 16 kurun: https://www.postgresql.org/download/windows/  - sonra tekrar çalıştırın." }
Write-Host "psql: $psql" -ForegroundColor Green
Write-Host ""

# 3. Bağlantı bilgileri (Enter = köşeli parantezdeki varsayılan)
$sunucu = if ($env:ODG_PGHOST) { $env:ODG_PGHOST } else { Sor "PostgreSQL sunucusu" "localhost" }
$port   = if ($env:ODG_PGPORT) { $env:ODG_PGPORT } else { Sor "Port" "5432" }
$kull   = if ($env:ODG_PGUSER) { $env:ODG_PGUSER } else { Sor "Kullanıcı adı" "postgres" }
if ($env:ODG_PGPASSWORD) { $sifre = $env:ODG_PGPASSWORD } else {
    $g = Read-Host "Şifre (kurulumda belirlediğiniz)" -AsSecureString
    $sifre = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($g))
}
$env:PGPASSWORD = $sifre
$env:PGCLIENTENCODING = 'UTF8'
$env:PGOPTIONS = '-c client_min_messages=warning'

function Psql([string[]]$arg) {
    # psql bilgi mesajlarını (NOTICE) stderr'e yazar; PowerShell 5 bunları hata sanmasın
    $ErrorActionPreference = 'Continue'
    $cikti = & $psql -h $sunucu -p $port -U $kull -v ON_ERROR_STOP=1 @arg 2>&1
    if ($LASTEXITCODE -ne 0) { throw ($cikti | Out-String) }
    $cikti
}

# 4. Veritabanı
try { Psql @('-d', 'postgres', '-tAc', 'select 1') | Out-Null }
catch { Dur "PostgreSQL'e bağlanılamadı. Kullanıcı adı/şifreyi ve servisin çalıştığını kontrol edin.`n$_" }
$var = (Psql @('-d', 'postgres', '-tAc', "select 1 from pg_database where datname = 'odg_db'") | Out-String).Trim()
if ($var -ne '1') {
    Write-Host "odg_db veritabanı oluşturuluyor..."
    try { Psql @('-d', 'postgres', '-c', "create database odg_db encoding 'UTF8' template template0") | Out-Null }
    catch { Dur "Veritabanı oluşturulamadı.`n$_" }
}
Write-Host "Şema ve demo verileri yükleniyor (varsa eski ODG verileri silinir)..."
try { Psql @('-q', '-d', 'odg_db', '-f', 'db\schema.sql', '-f', 'db\seed.sql') | Out-Null }
catch { Dur "Şema yüklenemedi.`n$_" }
if (Test-Path uploads) { Remove-Item uploads -Recurse -Force }
Write-Host "Veritabanı hazır." -ForegroundColor Green

# 5. Uygulama
$env:DB_URL = "jdbc:postgresql://${sunucu}:${port}/odg_db?currentSchema=odg"
$env:DB_USERNAME = $kull
$env:DB_PASSWORD = $sifre
if (Get-NetTCPConnection -LocalPort 8090 -State Listen -ErrorAction SilentlyContinue) {
    Dur "8090 portu başka bir program tarafından kullanılıyor. O programı kapatıp tekrar deneyin."
}
Write-Host ""
Write-Host "Uygulama başlatılıyor. İlk çalıştırmada Maven bağımlılıkları internetten indirilir (birkaç dakika sürebilir)."
Write-Host "Hazır olunca tarayıcıda http://localhost:8090 açılır." -ForegroundColor Cyan
Write-Host "Demo hesapları giriş ekranında; hepsinin şifresi: Odg2026!" -ForegroundColor Cyan
Write-Host "Durdurmak için bu pencerede Ctrl+C."
Write-Host ""
if (-not $env:ODG_TARAYICI_ACMA) {
    Start-Process powershell -WindowStyle Hidden -ArgumentList '-NoProfile', '-Command',
        'for($i=0;$i -lt 300;$i++){try{Invoke-WebRequest http://localhost:8090/api/health/db -UseBasicParsing -TimeoutSec 2 | Out-Null; Start-Process http://localhost:8090; break}catch{Start-Sleep 2}}'
}
& "$PSScriptRoot\mvnw.cmd" -q spring-boot:run
