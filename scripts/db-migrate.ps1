#Requires -Version 5.1
<#
.SYNOPSIS
    数据库迁移：在两台电脑之间搬运 photo_studio 库。

.DESCRIPTION
    -Mode Export  用 mysqldump 把当前库导出成一个 .sql 文件（逻辑备份，与 MySQL 小版本无关）。
    -Mode Import  把导出的 .sql 文件灌进另一台电脑的 MySQL。

    只导出业务库，不导出 mysql 系统库，因此不会把账号权限一起带过去；
    新机器上用 scripts/setup-db.ps1 -ConfigOnly 重新建账号、写配置即可。

.EXAMPLE
    .\db-migrate.ps1 -Mode Export
    .\db-migrate.ps1 -Mode Import -File .\backup\photo_studio_20270120_101500.sql
#>
[CmdletBinding()]
param(
    [ValidateSet('Export', 'Import')]
    [string]$Mode = 'Export',
    [string]$File,
    [string]$MysqlBin,
    [string]$DbHost = '127.0.0.1',
    [int]$Port = 3306,
    [string]$Database = 'photo_studio',
    [string]$User = 'root'
)

$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $PSScriptRoot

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

if ($Database -notmatch '^[A-Za-z0-9_]+$') {
    throw "库名 '$Database' 只能包含字母、数字和下划线。"
}

$dbPassword = Read-PlainPassword "$User@${DbHost}:$Port 的密码"
$env:MYSQL_PWD = $dbPassword

try {
    if ($Mode -eq 'Export') {
        $dumpExe = Resolve-MySqlTool 'mysqldump.exe' $MysqlBin
        if (-not $File) {
            $stamp = Get-Date -Format 'yyyyMMdd_HHmmss'
            $File = Join-Path $projectRoot "backup\${Database}_$stamp.sql"
        }
        $outDir = Split-Path -Parent $File
        if (-not (Test-Path $outDir)) { New-Item -ItemType Directory -Force -Path $outDir | Out-Null }

        Write-Host "导出 $Database -> $File" -ForegroundColor Cyan
        $dumpArgs = @(
            '-h', $DbHost, '-P', "$Port", '-u', $User,
            '--single-transaction',
            '--no-tablespaces',
            '--set-gtid-purged=OFF',
            '--default-character-set=utf8mb4',
            '--databases', $Database,
            "--result-file=$File"
        )
        & $dumpExe @dumpArgs
        if ($LASTEXITCODE -ne 0) { throw "mysqldump 失败（退出码 $LASTEXITCODE）" }

        $sizeMb = [math]::Round((Get-Item $File).Length / 1MB, 2)
        Write-Host "完成，文件大小 $sizeMb MB" -ForegroundColor Green
        Write-Host '把这个 .sql 文件拷到新电脑（U 盘 / 网盘 / Git LFS 均可），然后执行：'
        Write-Host "  .\db-migrate.ps1 -Mode Import -File <文件路径>" -ForegroundColor Yellow
    }
    else {
        if (-not $File) { throw '导入模式必须用 -File 指定 .sql 文件路径。' }
        if (-not (Test-Path $File)) { throw "找不到文件：$File" }

        $mysqlExe = Resolve-MySqlTool 'mysql.exe' $MysqlBin
        Write-Host "导入 $File -> $DbHost`:$Port" -ForegroundColor Cyan
        $importArgs = @(
            '--default-character-set=utf8mb4',
            '-h', $DbHost, '-P', "$Port", '-u', $User
        )
        $proc = Start-Process -FilePath $mysqlExe -ArgumentList $importArgs `
            -RedirectStandardInput $File -NoNewWindow -Wait -PassThru
        if ($proc.ExitCode -ne 0) { throw "导入失败（退出码 $($proc.ExitCode)）" }

        Write-Host '完成。' -ForegroundColor Green
        Write-Host '别忘了在新机器上执行一次（重建应用账号并写本地配置）：'
        Write-Host '  .\setup-db.ps1 -ConfigOnly' -ForegroundColor Yellow
    }
}
finally {
    $env:MYSQL_PWD = $null
}

Write-Host ''
