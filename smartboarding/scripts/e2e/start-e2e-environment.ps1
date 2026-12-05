param(
	[switch]$Headless
)

if ($MyInvocation.InvocationName -ne '.') {
	throw 'Dot-source this script so E2E credentials remain available to Maven in the current PowerShell session.'
}

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$backendRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$workspaceRoot = (Resolve-Path (Join-Path $backendRoot '..')).Path
$frontendRoot = Join-Path $workspaceRoot 'frontend'
$mockScript = Join-Path $PSScriptRoot 'local_test_providers.py'
$backendScript = Join-Path $PSScriptRoot 'start-e2e-backend.ps1'
$environmentScript = Join-Path $PSScriptRoot 'load-e2e-environment.ps1'
$credentialRoot = Join-Path $env:LOCALAPPDATA 'SmartBoardingE2E'
$logRoot = Join-Path $backendRoot 'target\e2e-logs'
$requiredDatabase = 'smartboarding_selenium_test'
$serviceProcesses = @{}

function Get-LoopbackListeners {
	param([int]$Port)

	return @(Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue |
		Where-Object LocalAddress -In @('127.0.0.1', '::1'))
}

function Test-TcpReady {
	param([int]$Port)

	$client = [System.Net.Sockets.TcpClient]::new()
	try {
		$pending = $client.BeginConnect('127.0.0.1', $Port, $null, $null)
		if (-not $pending.AsyncWaitHandle.WaitOne(1000)) {
			return $false
		}
		$client.EndConnect($pending)
		return $true
	} catch {
		return $false
	} finally {
		$client.Dispose()
	}
}

function Get-ServiceLogPath {
	param(
		[string]$ServiceName,
		[string]$Stream
	)

	return Join-Path $logRoot "$ServiceName.$Stream.log"
}

function Start-LoggedProcess {
	param(
		[string]$ServiceName,
		[string]$FilePath,
		[string]$Arguments
	)

	$stdoutPath = Get-ServiceLogPath $ServiceName 'out'
	$stderrPath = Get-ServiceLogPath $ServiceName 'err'
	$process = Start-Process -FilePath $FilePath -ArgumentList $Arguments -PassThru -WindowStyle Hidden `
		-RedirectStandardOutput $stdoutPath -RedirectStandardError $stderrPath
	$serviceProcesses[$ServiceName] = $process
	Write-Output "Started $ServiceName (PID $($process.Id)); logs: $stdoutPath and $stderrPath."
}

function Wait-HttpReady {
	param(
		[string]$ServiceName,
		[string]$Url,
		[int]$TimeoutSeconds,
		[string]$ProcessKey,
		[switch]$RequireLoopbackHealth
	)

	$deadline = [DateTime]::UtcNow.AddSeconds($TimeoutSeconds)
	while ([DateTime]::UtcNow -lt $deadline) {
		if ($ProcessKey -and $serviceProcesses.ContainsKey($ProcessKey) -and
				$serviceProcesses[$ProcessKey].HasExited) {
			throw "$ServiceName exited with code $($serviceProcesses[$ProcessKey].ExitCode). Check its logs under $logRoot."
		}
		try {
			$response = Invoke-WebRequest -Uri $Url -Method Get -UseBasicParsing -TimeoutSec 2
			if ($response.StatusCode -ge 200 -and $response.StatusCode -lt 300) {
				if (-not $RequireLoopbackHealth) {
					return
				}
				$health = $response.Content | ConvertFrom-Json
				if ($health.ok -eq $true -and $health.bind -eq '127.0.0.1') {
					return
				}
			}
		} catch {
			Start-Sleep -Milliseconds 500
			continue
		}
		Start-Sleep -Milliseconds 500
	}
	throw "$ServiceName did not become ready at $Url within $TimeoutSeconds seconds. Check its logs under $logRoot."
}

if (-not (Test-Path -LiteralPath (Join-Path $frontendRoot 'node_modules\vite\bin\vite.js'))) {
	throw "Vite dependencies are missing under $frontendRoot. Run npm ci in the frontend directory."
}
if (-not (Test-Path -LiteralPath (Join-Path $frontendRoot '.env.e2e'))) {
	throw "Missing E2E frontend environment file: $(Join-Path $frontendRoot '.env.e2e')"
}
$e2eFrontendEnvironment = Get-Content -Raw -LiteralPath (Join-Path $frontendRoot '.env.e2e')
if ($e2eFrontendEnvironment -notmatch '(?m)^VITE_API_BASE_URL=http://127\.0\.0\.1:8082/api\s*$') {
	throw 'frontend\.env.e2e must target the isolated E2E backend at http://127.0.0.1:8082/api.'
}
if (-not (Test-Path -LiteralPath $mockScript) -or -not (Test-Path -LiteralPath $backendScript)) {
	throw 'The E2E mock or guarded backend startup script is missing.'
}
foreach ($requiredFile in @(
	'fixture-manifest.json',
	'student-credential.xml',
	'owner-credential.xml',
	'admin-credential.xml',
	'jwt-secret.xml',
	'admin-provisioning-credential.xml'
)) {
	if (-not (Test-Path -LiteralPath (Join-Path $credentialRoot $requiredFile))) {
		throw "Missing required DPAPI-protected E2E configuration file: $requiredFile"
	}
}

$npm = Get-Command npm.cmd -ErrorAction Stop
$python = Get-Command python.exe -ErrorAction Stop
& $python.Source -c 'import aiosmtpd'
if ($LASTEXITCODE -ne 0) {
	throw 'Python module aiosmtpd is required for the local SMTP sink. Install it with: python -m pip install aiosmtpd'
}

$mongoListeners = Get-LoopbackListeners 27017
if ($mongoListeners.Count -eq 0 -or -not (Test-TcpReady 27017)) {
	throw "MongoDB must already be listening on loopback port 27017; E2E database must remain $requiredDatabase."
}

$occupiedTestPorts = @(5175, 8082, 8090, 8091, 1025)
foreach ($port in $occupiedTestPorts) {
	$listeners = @(Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue)
	if ($listeners.Count -gt 0 -and (Get-LoopbackListeners $port).Count -eq 0) {
		throw "Port $port is occupied by a non-loopback listener; refusing to replace it."
	}
}

New-Item -ItemType Directory -Path $logRoot -Force | Out-Null

$providerReady = $false
if (Get-LoopbackListeners 8090) {
	Wait-HttpReady 'Supabase/Groq mock' 'http://127.0.0.1:8090/healthz' 5 -RequireLoopbackHealth
	$providerReady = $true
	Write-Output 'Supabase/Groq mock is already healthy on loopback port 8090.'
}
$stripeReady = $false
if (Get-LoopbackListeners 8091) {
	Wait-HttpReady 'Stripe mock' 'http://127.0.0.1:8091/healthz' 5 -RequireLoopbackHealth
	$stripeReady = $true
	Write-Output 'Stripe mock is already healthy on loopback port 8091.'
}

if (($providerReady -or $stripeReady) -and -not ($providerReady -and $stripeReady)) {
	throw 'Only one local provider mock is healthy. The combined mock process owns both ports; start or stop it as a pair before continuing.'
}

if (-not $providerReady -or -not $stripeReady) {
	Start-LoggedProcess 'provider-mocks' $python.Source "-u `"$mockScript`""
	if (-not $providerReady) {
		Wait-HttpReady 'Supabase/Groq mock' 'http://127.0.0.1:8090/healthz' 15 'provider-mocks' -RequireLoopbackHealth
	}
	if (-not $stripeReady) {
		Wait-HttpReady 'Stripe mock' 'http://127.0.0.1:8091/healthz' 15 'provider-mocks' -RequireLoopbackHealth
	}
}

if (-not (Get-LoopbackListeners 1025)) {
	Start-LoggedProcess 'smtp-sink' $python.Source '-m aiosmtpd -n -l 127.0.0.1:1025'
	$deadline = [DateTime]::UtcNow.AddSeconds(15)
	while ([DateTime]::UtcNow -lt $deadline -and -not (Test-TcpReady 1025)) {
		if ($serviceProcesses['smtp-sink'].HasExited) {
			throw "Local SMTP sink exited with code $($serviceProcesses['smtp-sink'].ExitCode). Check its logs under $logRoot."
		}
		Start-Sleep -Milliseconds 500
	}
}
if (-not (Test-TcpReady 1025)) {
	throw 'Local SMTP sink is not accepting loopback connections on port 1025.'
}

. $environmentScript -Headless:$Headless

$backendReady = $false
if (Get-LoopbackListeners 8082) {
	Wait-HttpReady 'E2E backend' 'http://127.0.0.1:8082/api/facilities' 5
	$backendReady = $true
	Write-Output 'E2E backend is already responding on loopback port 8082.'
}
if (-not $backendReady) {
	$powerShell = (Get-Process -Id $PID).Path
	Start-LoggedProcess 'e2e-backend' $powerShell "-NoProfile -ExecutionPolicy Bypass -File `"$backendScript`""
	Wait-HttpReady 'E2E backend' 'http://127.0.0.1:8082/api/facilities' 180 'e2e-backend'
}

$frontendReady = $false
if (Get-LoopbackListeners 5175) {
	Wait-HttpReady 'E2E frontend' 'http://127.0.0.1:5175/' 5
	$frontendReady = $true
	Write-Output 'E2E frontend is already responding on loopback port 5175.'
}
if (-not $frontendReady) {
	Start-LoggedProcess 'e2e-frontend' $npm.Source "--prefix `"$frontendRoot`" run dev:e2e"
	Wait-HttpReady 'E2E frontend' 'http://127.0.0.1:5175/' 60 'e2e-frontend'
}

Write-Output "E2E services are ready. Database: $requiredDatabase; frontend: http://localhost:5175; backend: http://localhost:8082."
Write-Output 'Run the Selenium suite from smartboarding in this same PowerShell session: .\mvnw.cmd ''-Dselenium.enabled=true'' ''-Dtest=*E2ETest'' test'
