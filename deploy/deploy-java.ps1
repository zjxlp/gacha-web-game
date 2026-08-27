﻿<#
.SYNOPSIS
  一键打包 + 部署 Java 微服务（gateway / auth-service / bag-service / system-service）到远程服务器。

.DESCRIPTION
  1. 本地 mvn clean package -DskipTests
  2. 过滤后打包每个后端服务源码（保留 target/*.jar、Dockerfile、pom.xml、src，排除 target 其他文件）
  3. scp 上传到服务器
  4. 服务器端解压 + 执行 docker compose build [services] + up -d

.PARAMETER Services
  可选，指定要部署的服务，逗号分隔。例：-Services auth-service,gateway
  不指定默认部署 4 个 Java 服务。

.NOTES
  用前填好 $Server* 变量。要求本机已装 Maven + JDK 21。
#>
param(
    [string[]]$Services = @("gateway", "auth-service", "bag-service", "system-service")
)

# ============== 服务器连接信息（按需修改） ==============
$ServerUser      = "ubuntu"
$ServerHost      = "106.52.179.225"
$ServerRemoteDir = "~/gacha-web-game"
$ServerSshPort   = 22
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

$ProjectRoot = Split-Path -Parent $PSScriptRoot
if (-not (Test-Path (Join-Path $ProjectRoot "docker-compose.yml"))) {
    $ProjectRoot = $PSScriptRoot
}
$BackendRoot = Join-Path $ProjectRoot "backend"

function Write-Step($msg) { Write-Host ""; Write-Host "==> $msg" -ForegroundColor Cyan }

# -------- Step 0. 校验服务名 --------
$ValidServices = @("gateway", "auth-service", "bag-service", "system-service")
foreach ($s in $Services) {
    if ($s -notin $ValidServices) { throw "无效服务名：$s；可选：$($ValidServices -join ', ')" }
    $path = Join-Path $BackendRoot $s
    if (-not (Test-Path $path)) { throw "找不到目录：$path" }
}

# -------- Step 1. Maven 打包 --------
Write-Step "1/5 Maven 打包（backend 根目录）"
Push-Location (Join-Path $ProjectRoot "backend")
try {
    mvn clean package -DskipTests
    if ($LASTEXITCODE -ne 0) { throw "mvn package 失败，exit code = $LASTEXITCODE" }
} finally {
    Pop-Location
}

# -------- Step 2. staging 每个服务 --------
Write-Step "2/5 整理 staging（保留 Dockerfile/pom.xml/src/target/*.jar，排除其他）"
$StagingDir = Join-Path $env:TEMP "gacha-deploy-staging-java"
if (Test-Path $StagingDir) { Remove-Item $StagingDir -Recurse -Force }
New-Item -ItemType Directory -Path (Join-Path $StagingDir "backend") -Force | Out-Null

foreach ($s in $Services) {
    $src = Join-Path $BackendRoot $s
    $dst = Join-Path $StagingDir "backend\$s"
    New-Item -ItemType Directory -Path $dst -Force | Out-Null

    # 文件级别：Dockerfile / pom.xml
    foreach ($f in @("Dockerfile", "pom.xml")) {
        $ff = Join-Path $src $f
        if (Test-Path $ff) { Copy-Item $ff $dst -Force }
    }
    # 目录：src
    $srcDir = Join-Path $src "src"
    if (Test-Path $srcDir) {
        $dstSrc = Join-Path $dst "src"
        if (Test-Path $dstSrc) { Remove-Item $dstSrc -Recurse -Force }
        Copy-Item $srcDir $dst -Recurse -Force
    }
    # target 目录：只复制 .jar 文件，保留 target 层级（Dockerfile 要 COPY target/*.jar）
    $targetDir = Join-Path $src "target"
    if (Test-Path $targetDir) {
        $dstTarget = Join-Path $dst "target"
        New-Item -ItemType Directory -Path $dstTarget -Force | Out-Null
        Get-ChildItem $targetDir -Filter *.jar | ForEach-Object {
            Copy-Item $_.FullName (Join-Path $dstTarget $_.Name) -Force
        }
    }
    Write-Host "    OK   $s" -ForegroundColor Green
}

# -------- Step 3. 打 zip --------
Write-Step "3/5 打包 zip"
$ZipOut = Join-Path $env:TEMP "gacha-backend-java.zip"
if (Test-Path $ZipOut) { Remove-Item $ZipOut -Force }
# 用 Python zipfile 强制正斜杠写入 zip（避免 Windows 反斜杠导致 Linux unzip 路径乱码）
$packPy = Join-Path $env:TEMP "gacha_pack_java.py"
@"
import os, sys, zipfile
src_dir, out_zip = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(out_zip, 'w', zipfile.ZIP_DEFLATED) as zf:
    for root, dirs, files in os.walk(src_dir):
        for name in files:
            full = os.path.join(root, name)
            rel = os.path.relpath(full, os.path.dirname(src_dir)).replace(os.sep, '/')
            zf.write(full, rel)
"@ | Set-Content -LiteralPath $packPy -Encoding UTF8
python $packPy (Join-Path $StagingDir "backend") $ZipOut
if ($LASTEXITCODE -ne 0) { throw "Python zip 打包失败" }
Remove-Item $packPy -Force

$zipSizeMB = [math]::Round((Get-Item $ZipOut).Length / 1MB, 2)
Write-Host "    打包完成：$ZipOut ($zipSizeMB MB)" -ForegroundColor Green
Remove-Item $StagingDir -Recurse -Force

# -------- Step 4. scp 上传 --------
Write-Step "4/5 scp 上传 backend.zip"
$RemoteZip = "$ServerRemoteDir/backend-java.zip"
Invoke-DeployScp -local $ZipOut -remote "${ServerUser}@${ServerHost}:${RemoteZip}"
Remove-Item $ZipOut -Force

# -------- Step 5. 服务器端解压 + build + up --------
Write-Step "5/5 服务器端：解压 + docker compose build + up -d（$($Services -join ', ')）"
$ServiceList = $Services -join ' '
$RemoteCmd = @"
set -e
cd $ServerRemoteDir
echo '[远程]  1. 解压'
rm -rf backend-tmp
mkdir -p backend
unzip -o -q backend-java.zip -d backend-tmp
# backend-tmp/backend/xxx  → 拷到 backend/（compose 里 build 路径是 ./backend/<service>）
for s in $ServiceList; do
  rm -rf backend/\$s
  cp -r backend-tmp/backend/\$s backend/\$s
done
rm -rf backend-tmp backend-java.zip
echo '[远程]  2. docker compose build --no-cache $ServiceList'
docker compose build --no-cache $ServiceList
echo '[远程]  3. docker compose up -d $ServiceList'
docker compose up -d $ServiceList
echo '[远程]  4. 等 5 秒...'
sleep 5
echo '[远程]  5. 查看容器状态'
docker compose ps $ServiceList
"@

Invoke-DeploySsh $RemoteCmd

Write-Step "完成 ✅"
Write-Host "部署完后健康检查：" -ForegroundColor Green
foreach ($s in $Services) {
    $portMap = @{ gateway=8080; 'auth-service'=8081; 'bag-service'=8082; 'system-service'=8083 }
    $p = $portMap[$s]
    $cmd = "  ssh " + $ServerUser + "@" + $ServerHost + "  curl -s http://localhost:" + $p + "/actuator/health || echo 无actuator接口"
    Write-Host $cmd -ForegroundColor Gray
}
