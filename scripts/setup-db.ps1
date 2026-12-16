#Requires -Version 5.1
<#
.SYNOPSIS
    初始化本地数据库环境，并写入后端的本地连接配置。

.DESCRIPTION
    默认流程：建库 -> 建应用账号 -> 导入 sql/schema.sql 与 sql/data.sql -> 写入 backend/config/application-local.yml。
    密码通过安全输入读取，不会出现在命令行参数、命令历史或对话记录中；
    生成的配置文件已在 .gitignore 中，不会被提交。

    已经建好库和账号、只想重写配置文件时，加 -ConfigOnly。

.EXAMPLE
    .\setup-db.ps1
    .\setup-db.ps1 -ConfigOnly
    .\setup-db.ps1 -MysqlBin 'D:\MySQL Server 8.4\bin'
#>
[CmdletBinding()]
param(
    [string]$MysqlBin,
    [string]$DbHost = '127.0.0.1',
    [int]$Port = 3306,
    [string]$Database = 'photo_studio',
    [string]$AppUser = 'studio_app',
    [string]$RootUser = 'root',
    [switch]$AllowRemote,
    [switch]$ConfigOnly,
    [switch]$SkipData
)

$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $PSScriptRoot
$configDir = Join-Path $projectRoot 'backend\config'
$configPath = Join-Path $configDir 'application-local.yml'
$sqlDir = Join-Path $projectRoot 'sql'

foreach ($name in @($Database, $AppUser, $RootUser)) {
    if ($name -notmatch '^[A-Za-z0-9_]+$') {
        throw "标识符 '$name' 只能包含字母、数字和下划线。"
    }
}

function Read-PlainPassword {
    param([string]$Prompt)
    $secure = Read-Host $Prompt -AsSecureString
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try {
        return [Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
    }
    finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }
}

function Read-WithDefault {
    param([string]$Prompt, [string]$Default)
    $value = Read-Host "$Prompt (默认 $Default)"
    if ([string]::IsNullOrWhiteSpace($value)) { return $Default }
    return $value.Trim()
}

function Resolve-MySqlTool {
    param([string]$Tool, [string]$ExplicitBin)
    if ($ExplicitBin) {
        $path = Join-Path $ExplicitBin $Tool
        if (Test-Path $path) { return $path }
        throw "在 '$ExplicitBin' 下找不到 $Tool"
    }
    $cmd = Get-Command $Tool -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $patterns = @(
        'C:\Program Files\MySQL\MySQL Server *\bin',
        'D:\MySQL Server *\bin',
        'D:\MySQL\MySQL Server *\bin',
        'C:\Program Files (x86)\MySQL\MySQL Server *\bin'
    )
    $dirs = $patterns |
        ForEach-Object { Get-Item $_ -ErrorAction SilentlyContinue } |
        Sort-Object Name -Descending
    foreach ($dir in $dirs) {
        $path = Join-Path $dir.FullName $Tool
        if (Test-Path $path) { return $path }
    }
    throw "找不到 $Tool，请用 -MysqlBin 指定 MySQL 的 bin 目录。"
}

function ConvertTo-MySqlString {
    param([string]$Value)
    # -replace 的替换串里只有 $ 有特殊含义，反斜杠按字面处理，因此替换串写两个反斜杠即表示"两个反斜杠"
    $escaped = $Value -replace '\\', '\\' -replace "'", "\\'"
    return "'$escaped'"
}

function ConvertTo-YamlSingleQuoted {
    param([string]$Value)
    return "'" + ($Value -replace "'", "''") + "'"
}

function Invoke-MySql {
    param([string]$Exe, [string[]]$Arguments, [string]$StdInFile)
    if ($StdInFile) {
        $proc = Start-Process -FilePath $Exe -ArgumentList $Arguments `
            -RedirectStandardInput $StdInFile -NoNewWindow -Wait -PassThru
        if ($proc.ExitCode -ne 0) {
            throw "执行失败（退出码 $($proc.ExitCode)）：$Exe"
        }
        return
    }
    & $Exe @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "执行失败（退出码 $LASTEXITCODE）：$Exe"
    }
}

Write-Host ''
Write-Host '=== 摄影工作室预约管理系统 · 本地数据库初始化 ===' -ForegroundColor Cyan
Write-Host ''

$DbHost = Read-WithDefault '数据库地址' $DbHost
$portInput = Read-WithDefault '数据库端口' "$Port"
if ($portInput -match '^\d+$') { $Port = [int]$portInput }
$Database = Read-WithDefault '数据库名' $Database
$AppUser = Read-WithDefault '应用账号名' $AppUser
Write-Host ''

$dbPassword = Read-PlainPassword '应用账号密码（至少 8 位，建议字母+数字）'
if ($dbPassword.Length -lt 8) { throw '密码长度不足 8 位。' }
$confirm = Read-PlainPassword '再输入一次应用账号密码'
if ($dbPassword -ne $confirm) { throw '两次输入的密码不一致，已取消。' }

if (-not $ConfigOnly) {
    $mysqlExe = Resolve-MySqlTool 'mysql.exe' $MysqlBin
    Write-Host ''
    Write-Host "使用客户端: $mysqlExe" -ForegroundColor DarkGray

    $rootPassword = Read-PlainPassword "MySQL 管理员（$RootUser）密码"

    $accountHost = if ($AllowRemote) { '%' } else { 'localhost' }
    $quotedUser = ConvertTo-MySqlString $AppUser
    $quotedPassword = ConvertTo-MySqlString $dbPassword

    $env:MYSQL_PWD = $rootPassword
    try {
        Write-Host ''
        Write-Host "1/3 建库 $Database ..." -ForegroundColor Yellow
        $createDb = "CREATE DATABASE IF NOT EXISTS ``$Database`` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
        Invoke-MySql $mysqlExe @('--default-character-set=utf8mb4', '-h', $DbHost, '-P', "$Port", '-u', $RootUser, '-e', $createDb)

        Write-Host "2/3 建账号 $AppUser@$accountHost 并授权 ..." -ForegroundColor Yellow
        $createUser = @(
            "CREATE USER IF NOT EXISTS $quotedUser@'$accountHost' IDENTIFIED BY $quotedPassword;",
            "ALTER USER $quotedUser@'$accountHost' IDENTIFIED BY $quotedPassword;",
            "GRANT ALL PRIVILEGES ON ``$Database``.* TO $quotedUser@'$accountHost';",
            'FLUSH PRIVILEGES;'
        ) -join ' '
        Invoke-MySql $mysqlExe @('--default-character-set=utf8mb4', '-h', $DbHost, '-P', "$Port", '-u', $RootUser, '-e', $createUser)

        Write-Host '3/3 导入建表与演示数据 ...' -ForegroundColor Yellow
        $schemaPath = Join-Path $sqlDir 'schema.sql'
        if (Test-Path $schemaPath) {
            Invoke-MySql $mysqlExe @('--default-character-set=utf8mb4', '-h', $DbHost, '-P', "$Port", '-u', $RootUser, $Database) $schemaPath
            Write-Host '    schema.sql 已导入' -ForegroundColor DarkGray
        }
        else {
            Write-Host "    未找到 $schemaPath，跳过（稍后执行）" -ForegroundColor DarkGray
        }

        if (-not $SkipData) {
            $dataPath = Join-Path $sqlDir 'data.sql'
            if (Test-Path $dataPath) {
                Invoke-MySql $mysqlExe @('--default-character-set=utf8mb4', '-h', $DbHost, '-P', "$Port", '-u', $RootUser, $Database) $dataPath
                Write-Host '    data.sql 已导入' -ForegroundColor DarkGray
            }
            else {
                Write-Host "    未找到 $dataPath，跳过（稍后执行）" -ForegroundColor DarkGray
            }
        }
    }
    finally {
        $env:MYSQL_PWD = $null
    }
}

# ---- 写入本地配置（密码只落到这个已被 gitignore 的文件里）----
$url = "jdbc:mysql://${DbHost}:${Port}/${Database}?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false"

# JWT 密钥随机生成（PRD 9.3：密钥写在配置文件中且不提交到公开仓库），长度 48 位
$jwtSecret = -join (1..48 | ForEach-Object { 'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789'[(Get-Random -Maximum 57)] })

$yaml = @"
# 本地数据库连接配置
# 由 scripts/setup-db.ps1 生成，密码与 JWT 密钥明文存放，请勿提交到 Git（已在 .gitignore 中）
spring:
  datasource:
    url: $url
    username: $(ConvertTo-YamlSingleQuoted $AppUser)
    password: $(ConvertTo-YamlSingleQuoted $dbPassword)
    driver-class-name: com.mysql.cj.jdbc.Driver

app:
  jwt:
    secret: '$(ConvertTo-YamlSingleQuoted $jwtSecret)'
"@

New-Item -ItemType Directory -Force -Path $configDir | Out-Null
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllText($configPath, $yaml + "`n", $utf8NoBom)

Write-Host ''
Write-Host "已写入配置: $configPath" -ForegroundColor Green

$gitignorePath = Join-Path $projectRoot '.gitignore'
$rule = 'backend/config/application-local.yml'
if (Test-Path $gitignorePath) {
    $existing = Get-Content $gitignorePath -Raw
    if ($existing -notmatch [regex]::Escape($rule)) {
        Add-Content -Path $gitignorePath -Value "`n$rule" -Encoding UTF8
        Write-Host '已在 .gitignore 中补充忽略规则' -ForegroundColor DarkGray
    }
}

Write-Host ''
Write-Host '后续步骤：' -ForegroundColor Cyan
Write-Host '  1. 确认 backend/src/main/resources/application.yml 中包含：'
Write-Host '     spring.config.import: optional:file:./config/application-local.yml'
Write-Host '  2. 后端从 backend 目录启动（配置文件按相对路径 ./config 读取）'
Write-Host '  3. 换电脑时见 scripts/db-migrate.ps1，或直接在新机器上重跑本脚本'
Write-Host '  4. 演示账号见 README：admin / Studio2027；客户 13800000001~13800000008 / Client2027'
Write-Host ''
