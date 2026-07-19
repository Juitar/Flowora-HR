$ErrorActionPreference = 'Stop'
$projectRoot = $PSScriptRoot
$backendPath = Join-Path $projectRoot 'backend'
$frontendPath = Join-Path $projectRoot 'frontend'
$backendEnvPath = Join-Path $backendPath '.env'

function Test-CommandAvailable {
    param([Parameter(Mandatory)][string]$Name)

    if (-not (Get-Command $Name -ErrorAction SilentlyContinue)) {
        throw "未找到 $Name，请先安装并加入 PATH。"
    }
}

function Import-DotEnv {
    param([Parameter(Mandatory)][string]$Path)

    foreach ($line in Get-Content -LiteralPath $Path) {
        $trimmed = $line.Trim()
        if ([string]::IsNullOrWhiteSpace($trimmed) -or $trimmed.StartsWith('#')) {
            continue
        }

        if ($trimmed -notmatch '^(?:export\s+)?(?<name>[A-Za-z_][A-Za-z0-9_]*)\s*=\s*(?<value>.*)$') {
            Write-Warning "忽略无法解析的 .env 行：$trimmed"
            continue
        }

        $name = $Matches.name
        $value = $Matches.value.Trim()
        if ($value.Length -ge 2) {
            $first = $value[0]
            $last = $value[$value.Length - 1]
            if (($first -eq '"' -and $last -eq '"') -or ($first -eq "'" -and $last -eq "'")) {
                $value = $value.Substring(1, $value.Length - 2)
            }
        }

        [Environment]::SetEnvironmentVariable($name, $value, 'Process')
    }
}

function Stop-ListenerOnPort {
    param([Parameter(Mandatory)][int]$Port)

    $listeners = @(Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue)
    foreach ($listener in $listeners) {
        $ownerPid = $listener.OwningProcess
        Write-Host "正在停止占用端口 $Port 的进程树（PID: $ownerPid）..." -ForegroundColor Yellow
        & taskkill.exe /PID $ownerPid /T /F | Out-Null
    }
}

if (-not (Test-Path -LiteralPath $backendEnvPath -PathType Leaf)) {
    throw "缺少 $backendEnvPath，请先复制 backend/.env.example 并填写本地环境配置。"
}

Import-DotEnv -Path $backendEnvPath

if ([string]::IsNullOrWhiteSpace($env:JAVA_HOME)) {
    throw 'backend/.env 未配置 JAVA_HOME，请填入本机 JDK 21 安装目录。'
}

$javaHome = [Environment]::ExpandEnvironmentVariables($env:JAVA_HOME).TrimEnd('\')
if (-not (Test-Path -LiteralPath $javaHome -PathType Container) -or
    -not (Test-Path -LiteralPath (Join-Path $javaHome 'bin\java.exe') -PathType Leaf)) {
    throw "JAVA_HOME 无效：$javaHome"
}

$env:JAVA_HOME = $javaHome
$env:Path = "$(Join-Path $javaHome 'bin');$env:Path"

Test-CommandAvailable 'mvn'
Test-CommandAvailable 'npm'

$mvnInfo = (& mvn -version 2>&1 | Out-String)
if ($mvnInfo -notmatch 'Java version:\s+21(?:[.]|\s|$)') {
    throw "Maven 当前使用的不是 Java 21，请先设置 JAVA_HOME。当前信息：`n$mvnInfo"
}

if (-not (Test-Path -LiteralPath (Join-Path $frontendPath 'node_modules') -PathType Container)) {
    throw '前端依赖未安装，请先在 frontend 目录执行 npm install。'
}

Stop-ListenerOnPort -Port 8080
Stop-ListenerOnPort -Port 5173

$backendCommand = "Write-Host 'Flowora HR backend: http://localhost:8080' -ForegroundColor Cyan; mvn spring-boot:run"
$frontendCommand = "Write-Host 'Flowora HR frontend: http://localhost:5173' -ForegroundColor Green; npm run dev"

Start-Process -FilePath 'powershell.exe' -WorkingDirectory $backendPath -ArgumentList '-NoExit', '-ExecutionPolicy', 'Bypass', '-Command', $backendCommand | Out-Null
Start-Process -FilePath 'powershell.exe' -WorkingDirectory $frontendPath -ArgumentList '-NoExit', '-ExecutionPolicy', 'Bypass', '-Command', $frontendCommand | Out-Null

Write-Host '前后端启动窗口已打开。' -ForegroundColor Yellow
Write-Host '前端: http://localhost:5173'
Write-Host '后端: http://localhost:8080'
