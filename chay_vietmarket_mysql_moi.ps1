# Windows PowerShell 5.1+; run from any folder.
param(
    [ValidateRange(1,65535)][int]$MySqlPort = 3307,
    [ValidatePattern('^[A-Za-z0-9_]+$')][string]$Database = 'vietmarket_demo50_vscode',
    [ValidateRange(1,65535)][int]$WebPort = 8081,
    [string]$LanAddress,
    [switch]$Demo
)
$ErrorActionPreference = 'Stop'
$bindAddress = '127.0.0.1'
if ($LanAddress) {
    $ip = $null
    if (![System.Net.IPAddress]::TryParse($LanAddress, [ref]$ip) -or $ip.AddressFamily -ne [System.Net.Sockets.AddressFamily]::InterNetwork) { throw 'Invalid IPv4 address.' }
    $o = $ip.GetAddressBytes()
    if (!($o[0] -eq 10 -or ($o[0] -eq 172 -and $o[1] -ge 16 -and $o[1] -le 31) -or ($o[0] -eq 192 -and $o[1] -eq 168)) -or !(Get-NetIPAddress -AddressFamily IPv4 -IPAddress $LanAddress -ErrorAction SilentlyContinue)) { throw 'Use the private IPv4 address assigned to this PC.' }
    if ($Demo) { throw 'Demo mode is local only.' }
    Write-Warning 'LAN exposes development accounts. Use only on a trusted private network.'
    $bindAddress = $LanAddress
}
Push-Location $PSScriptRoot
$previous = @{}
try {
    if (!(Test-Path 'pom.xml') -or !(Test-Path 'src/main/resources/demo-catalog-50.tsv')) { throw 'Project files missing. Extract the entire ZIP first.' }
    $null = Get-Command java -ErrorAction Stop
    $null = Get-Command mvn -ErrorAction Stop
    if (Get-NetTCPConnection -LocalPort $WebPort -State Listen -ErrorAction SilentlyContinue) { throw "Web port $WebPort is in use. Stop old web with Ctrl+C, or use -WebPort 8082." }
    $settings = @{
        SPRING_PROFILES_ACTIVE = ''
        VIETMARKET_LOCAL_RESET_ENABLED = 'false'
        VIETMARKET_TEST_ACCOUNTS_ENABLED = 'true'
        VIETMARKET_DEMO_PRODUCTS_ENABLED = 'true'
        VIETMARKET_MAIL_ENABLED = 'false'
        SERVER_ADDRESS = $bindAddress
        SERVER_PORT = "$WebPort"
        VIETMARKET_BASE_URL = "http://${bindAddress}:$WebPort"
        SPRING_JPA_HIBERNATE_DDL_AUTO = 'update'
    }
    if ($Demo) {
        $settings.SPRING_PROFILES_ACTIVE = 'demo'
        $settings.SPRING_DATASOURCE_URL = 'jdbc:h2:mem:vietmarket_demo;MODE=MySQL;DB_CLOSE_DELAY=-1;NON_KEYWORDS=USER,ORDER'
        $settings.SPRING_DATASOURCE_DRIVER_CLASS_NAME = 'org.h2.Driver'
        $settings.SPRING_DATASOURCE_USERNAME = 'sa'
        $settings.SPRING_DATASOURCE_PASSWORD = ''
        $settings.SPRING_JPA_HIBERNATE_DDL_AUTO = 'create-drop'
        $settings.VIETMARKET_UPLOAD_DIR = (Join-Path $PSScriptRoot 'demo-uploads')
    } else {
        if (!(Test-NetConnection -ComputerName 127.0.0.1 -Port $MySqlPort -InformationLevel Quiet -WarningAction SilentlyContinue)) { throw "MySQL port $MySqlPort is not reachable. Start MySQL96, or use -Demo." }
        $secret = Read-Host 'Nhap mat khau MySQL root' -AsSecureString
        $settings.SPRING_DATASOURCE_URL = "jdbc:mysql://127.0.0.1:$MySqlPort/${Database}?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Ho_Chi_Minh&createDatabaseIfNotExist=true&allowPublicKeyRetrieval=true&useSSL=false"
        $settings.SPRING_DATASOURCE_DRIVER_CLASS_NAME = 'com.mysql.cj.jdbc.Driver'
        $settings.SPRING_DATASOURCE_USERNAME = 'root'
        $settings.SPRING_DATASOURCE_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
        $settings.VIETMARKET_UPLOAD_DIR = (Join-Path $PSScriptRoot 'uploads-demo50-vscode')
        Write-Host "MySQL 127.0.0.1:$MySqlPort / $Database"
    }
    foreach ($name in $settings.Keys) {
        $previous[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
        [Environment]::SetEnvironmentVariable($name, $settings[$name], 'Process')
    }
    Write-Host "Web: http://${bindAddress}:$WebPort"
    # Avoid clean: Windows can lock an old running JAR. Never kill unrelated Java processes.
    mvn package -DskipTests
    if ($LASTEXITCODE -ne 0) { throw "Maven build failed ($LASTEXITCODE). Stop the old app if the JAR is locked." }
    java -jar .\target\vietmarket-1.0.0.jar
    if ($LASTEXITCODE -ne 0) { throw "Java stopped ($LASTEXITCODE). See the first error above." }
} finally {
    foreach ($name in $previous.Keys) { [Environment]::SetEnvironmentVariable($name, $previous[$name], 'Process') }
    Pop-Location
}
