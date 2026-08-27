﻿﻿﻿<#
.SYNOPSIS
  一键部署 fast-service（Python AI 服务）到远程服务器。

.DESCRIPTION
  1. 本地过滤后打包（排除 venv / __pycache__ / .pyc / .env / .git 等）
  2. scp 上传 zip 到服务器
  3. 服务器端 unzip + docker compose build --no-cache + up -d + 查看日志

.NOTES
  使用前请先填好下面 3 个 $Server* 变量。
  要求：本机能 ssh/scp 到服务器（推荐配置 SSH Key，免密码）。
#>

# ============== 服务器连接信息（按需修改） ==============
$ServerUser      = "ubuntu"                    # 服务器登录用户名（阿里云Ubuntu默认为ubuntu）
$ServerHost      = "106.52.179.225"            # 服务器公网 IP 或域名
$ServerRemoteDir = "~/gacha-web-game"          # 服务器项目根目录
$ServerSshPort   = 22                          # SSH 端口（默认 22）
# 本机 SSH 私钥路径（.pem 文件或 .ssh/id_rsa），配置了 SSH Config (Host gacha) 就留空
$SshPrivateKey   = "C:\Users\27493\.ssh\zjx.pem"
# ======================================================

$ErrorActionPreference = "Stop"

# ---------- 根据私钥路径拼装 ssh/scp 公共参数 ----------
$_sshKeyArg = @()
if ($SshPrivateKey -and (Test-Path -LiteralPath $SshPrivateKey)) {
    $_sshKeyArg = @('-i', $SshPrivateKey)
}
function Invoke-DeploySsh([string]$remoteCommand) {
    $clean = $remoteCommand -replace "`r", ""
    & ssh @_sshKeyArg -o StrictHostKeyChecking=no -p $ServerSshPort "${ServerUser}@${ServerHost}" $clean
    if ($LASTEXITCODE -ne 0) { throw "ssh 执行失败（exit=$LASTEXITCODE）" }
}
function Invoke-DeployScp([string]$local, [string]$remote, [switch]$Recurse) {
    $scpArgs = $_sshKeyArg + @('-o', 'StrictHostKeyChecking=no', '-P', $ServerSshPort)
    if ($Recurse) { $scpArgs += @('-r') }
    $scpArgs += @($local, $remote)
    & scp @scpArgs
    if ($LASTEXITCODE -ne 0) { throw "scp 执行失败（exit=$LASTEXITCODE）" }
}
$ProjectRoot     = Split-Path -Parent $PSScriptRoot   # 脚本目录 = d:\gacha-web-game 父级？不，脚本放项目根 deploy/，所以 PSScriptRoot=deploy，ProjectRoot=项目根
if (-not (Test-Path (Join-Path $ProjectRoot "docker-compose.yml"))) {
    # 兼容脚本直接放项目根目录的情况
    $ProjectRoot = $PSScriptRoot
}
$ServiceSource   = Join-Path $ProjectRoot "fast-service"
$ZipOut          = Join-Path $env:TEMP "gacha-fast-service.zip"
$RemoteZip       = "$ServerRemoteDir/fast-service.zip"

function Write-Step($msg) {
    Write-Host ""
    Write-Host "==> $msg" -ForegroundColor Cyan
}

if (-not (Test-Path $ServiceSource)) {
    throw "找不到 fast-service 目录：$ServiceSource，请把本脚本放在项目根目录或 deploy/ 子目录。"
}

# -------- Step 1. 清理旧 zip / staging --------
Write-Step "1/5 清理临时文件"
if (Test-Path $ZipOut) { Remove-Item $ZipOut -Force }

# -------- Step 2. 把需要的文件复制到 staging，排除垃圾 --------
Write-Step "2/5 过滤并打包（排除 venv / __pycache__ / .pyc / .env / .git 等）"
$StagingDir = Join-Path $env:TEMP "gacha-deploy-staging-fast-service"
if (Test-Path $StagingDir) { Remove-Item $StagingDir -Recurse -Force }
New-Item -ItemType Directory -Path (Join-Path $StagingDir "fast-service") -Force | Out-Null

$ExcludeDirs   = @('venv', '__pycache__', '.git', '.pytest_cache')
$ExcludeFileExt = @('.pyc', '.pyo')
$ExcludeFileNames = @('.env', '.DS_Store', 'start.bat', 'fast-service.zip', '.env.example')
$ExcludeFileMatch = @('*.pyc', '*.pyo')

$copiedCount = 0
Get-ChildItem -Path $ServiceSource -Recurse -File -ErrorAction SilentlyContinue | ForEach-Object {
    $skip = $false
    $full = $_.FullName
    # 目录级排除（按路径片段对比）
    foreach ($d in $ExcludeDirs) {
        if ($full -like "*\$d\*" -or $full -like "*\$d") { $skip = $true; break }
    }
    if ($skip) { return }
    # 文件名精确排除
    if ($_.Name -in $ExcludeFileNames) { return }
    # 扩展名排除
    if ($_.Extension -in $ExcludeFileExt) { return }
    # 匹配模式排除
    foreach ($pat in $ExcludeFileMatch) {
        if ($_.Name -like $pat) { $skip = $true; break }
    }
    if ($skip) { return }

    $relative = $full.Substring($ServiceSource.Length + 1)
    $dest = Join-Path $StagingDir "fast-service\$relative"
    $destDir = Split-Path $dest -Parent
    if (-not (Test-Path $destDir)) { New-Item -ItemType Directory -Path $destDir -Force | Out-Null }
    Copy-Item -LiteralPath $full -Destination $dest -Force
    $copiedCount++
}
Write-Host "    共复制 $copiedCount 个文件" -ForegroundColor Gray

# 用 Python zipfile 强制正斜杠写入 zip（PowerShell Compress-Archive 写反斜杠，Linux unzip 会读成乱码路径）
$packPy = Join-Path $env:TEMP "gacha_pack_fast.py"
@"
import os, sys, zipfile
src_dir, out_zip = sys.argv[1], sys.argv[2]
prefix = os.path.basename(src_dir.rstrip(os.sep)) + os.sep  # 'fast-service/'
with zipfile.ZipFile(out_zip, 'w', zipfile.ZIP_DEFLATED) as zf:
    for root, dirs, files in os.walk(src_dir):
        for name in files:
            full = os.path.join(root, name)
            rel = os.path.relpath(full, os.path.dirname(src_dir)).replace(os.sep, '/')
            # zip 里每条路径写成 fast-service/app/xxx.py（正斜杠），Linux unzip 就正确
            zf.write(full, rel)
"@ | Set-Content -LiteralPath $packPy -Encoding UTF8
python $packPy (Join-Path $StagingDir "fast-service") $ZipOut
if ($LASTEXITCODE -ne 0) { throw "Python zip 打包失败" }
Remove-Item $packPy -Force

$zipSizeMB = [math]::Round((Get-Item $ZipOut).Length / 1MB, 2)
Write-Host "    打包完成：$ZipOut ($zipSizeMB MB)" -ForegroundColor Green
Remove-Item $StagingDir -Recurse -Force

# -------- Step 3. scp 上传 --------
Write-Step "3/5 scp 上传到 ${ServerUser}@${ServerHost}:${RemoteZip}"
Invoke-DeployScp -local $ZipOut -remote "${ServerUser}@${ServerHost}:${RemoteZip}"
Remove-Item $ZipOut -Force    # 上传完清本地 zip

# -------- Step 4. 服务器端解压 + build + 重启 --------
Write-Step "4/5 服务器端：解压 + docker compose build fast-service + up -d"
$RemoteCmd = @"
set -e
cd $ServerRemoteDir
echo '[远程]  1. 清理旧 fast-service 目录'
rm -rf fast-service
echo '[远程]  2. 解压 fast-service.zip'
unzip -o -q fast-service.zip
rm -f fast-service.zip
echo '[远程]  3. docker compose build --no-cache fast-service'
docker compose build --no-cache fast-service
echo '[远程]  4. docker compose up -d fast-service'
docker compose up -d fast-service
echo '[远程]  5. 等待 3 秒...'
sleep 3
echo '[远程]  6. 最近 60 行日志'
docker compose logs --tail 60 fast-service
"@

Invoke-DeploySsh $RemoteCmd

Write-Step "5/5 完成"
Write-Host "如果上面日志出现 uvicorn 启动信息（Started server process）无红字错误，即部署成功。" -ForegroundColor Green
$healthCmd = "ssh " + $ServerUser + "@" + $ServerHost + "  curl -s http://localhost:8085/health"
Write-Host ("验证健康检查命令：" + $healthCmd) -ForegroundColor Gray
