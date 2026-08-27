<#
.SYNOPSIS
  一键部署项目配置文件 + 前端 dist 到远程服务器（不涉及代码构建/build）。

.DESCRIPTION
  上传以下内容到服务器：
    - docker-compose.yml
    - .env                （密码/密钥，上传前会检查文件存在）
    - deploy/mysql/init.sql
    - deploy/nginx/nginx.conf
    - frontend/dist/      （前端打包产物，未打包会提示）

.NOTES
  用前填好 $Server* 变量。脚本只上传配置+静态资源，
  不自动 docker compose up（怕影响正在跑的中间件）；
  上传完按提示手动执行 docker compose 相关命令。
#>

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

function Write-Step($msg) { Write-Host ""; Write-Host "==> $msg" -ForegroundColor Cyan }

# 检查关键文件是否存在
Write-Step "0/n 前置检查"
$checks = @(
    @("docker-compose.yml",               (Join-Path $ProjectRoot "docker-compose.yml")),
    @(".env",                              (Join-Path $ProjectRoot ".env")),
    @("deploy/nginx/nginx.conf",           (Join-Path $ProjectRoot "deploy/nginx/nginx.conf")),
    @("deploy/mysql/init.sql",             (Join-Path $ProjectRoot "deploy/mysql/init.sql"))
)
foreach ($c in $checks) {
    if (-not (Test-Path $c[1])) {
        Write-Warning "缺失文件：$($c[0]) （路径 $($c[1])）"
    } else {
        Write-Host "    OK   $($c[0])" -ForegroundColor Green
    }
}
$frontendDist = Join-Path $ProjectRoot "frontend/dist"
if (-not (Test-Path (Join-Path $frontendDist "index.html"))) {
    Write-Warning "frontend/dist/index.html 不存在，请先执行 'cd frontend && pnpm build'"
} else {
    Write-Host "    OK   frontend/dist/" -ForegroundColor Green
}

# -------- Step 1. 上传 docker-compose.yml / .env --------
Write-Step "1/5 上传 docker-compose.yml 和 .env"
Invoke-DeployScp -local (Join-Path $ProjectRoot "docker-compose.yml") -remote "${ServerUser}@${ServerHost}:${ServerRemoteDir}/docker-compose.yml"

if (Test-Path (Join-Path $ProjectRoot ".env")) {
    Invoke-DeployScp -local (Join-Path $ProjectRoot ".env") -remote "${ServerUser}@${ServerHost}:${ServerRemoteDir}/.env"
}

# -------- Step 2. 上传 deploy/mysql/init.sql --------
Write-Step "2/5 上传 deploy/mysql/init.sql"
$RemoteDeployDir = "$ServerRemoteDir/deploy"
Invoke-DeploySsh "mkdir -p $RemoteDeployDir/mysql $RemoteDeployDir/nginx"
if (Test-Path (Join-Path $ProjectRoot "deploy/mysql/init.sql")) {
    Invoke-DeployScp -local (Join-Path $ProjectRoot "deploy/mysql/init.sql") -remote "${ServerUser}@${ServerHost}:${RemoteDeployDir}/mysql/init.sql"
}

# -------- Step 3. 上传 deploy/nginx/nginx.conf --------
Write-Step "3/5 上传 deploy/nginx/nginx.conf"
if (Test-Path (Join-Path $ProjectRoot "deploy/nginx/nginx.conf")) {
    Invoke-DeployScp -local (Join-Path $ProjectRoot "deploy/nginx/nginx.conf") -remote "${ServerUser}@${ServerHost}:${RemoteDeployDir}/nginx/nginx.conf"
}

# -------- Step 4. 上传 frontend/dist --------
Write-Step "4/5 上传 frontend/dist（先清空服务器端旧 dist）"
if (Test-Path $frontendDist) {
    Invoke-DeploySsh "rm -rf $ServerRemoteDir/frontend/dist && mkdir -p $ServerRemoteDir/frontend/dist"
    # 用 scp -r 传 dist 目录（dist 是产物，没 node_modules）
    Invoke-DeployScp -Recurse -local $frontendDist -remote "${ServerUser}@${ServerHost}:$ServerRemoteDir/frontend/"
    Write-Host "    上传完成" -ForegroundColor Green
} else {
    Write-Warning "跳过 frontend/dist 上传（目录不存在，请先 pnpm build）"
}

# -------- Step 5. 最终提示 --------
Write-Step "5/5 全部上传完成 ✅"
Write-Host "请 SSH 到服务器执行（按场景选择）："
Write-Host "  # 首次部署 / 全量重启"
Write-Host "  cd $ServerRemoteDir && docker compose up -d"
Write-Host ""
Write-Host "  # 只改了 nginx.conf 或 docker-compose.yml / .env"
Write-Host "  cd $ServerRemoteDir && docker compose up -d --force-recreate nginx"
Write-Host ""
Write-Host "  # 只改了前端 dist（nginx 直接读 bind mount，不用重启容器，浏览器清缓存即可）"
Write-Host "  # 无需执行命令"
Write-Host ""
Write-Host "验证：curl -s http://localhost/ （应返回前端 index.html）"
