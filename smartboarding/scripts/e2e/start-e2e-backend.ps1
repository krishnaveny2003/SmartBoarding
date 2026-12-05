$ErrorActionPreference = 'Stop'

$backendRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$credentialRoot = Join-Path $env:LOCALAPPDATA 'SmartBoardingE2E'
$jwtPath = Join-Path $credentialRoot 'jwt-secret.xml'
$adminKeyPath = Join-Path $credentialRoot 'admin-provisioning-credential.xml'

if (Get-NetTCPConnection -State Listen -LocalPort 8082 -ErrorAction SilentlyContinue) {
	throw 'Port 8082 is already in use. Refusing to stop or replace an existing process.'
}

foreach ($port in @(27017, 8090, 8091, 1025)) {
	$listeners = @(Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue)
	if ($listeners.Count -ne 1 -or $listeners[0].LocalAddress -notin @('127.0.0.1', '::1')) {
		throw "Required E2E dependency on loopback port $port is not ready."
	}
}

if (-not (Test-Path -LiteralPath $adminKeyPath)) {
	throw 'Missing DPAPI-protected administrator provisioning key.'
}
$adminCredential = Import-Clixml -LiteralPath $adminKeyPath
if ($adminCredential -isnot [System.Management.Automation.PSCredential] -or
		$adminCredential.UserName -ne 'E2E_ADMIN_PROVISIONING_KEY' -or
		$adminCredential.GetNetworkCredential().Password.Length -lt 32) {
	throw 'The protected E2E administrator provisioning key is invalid.'
}

if (-not (Test-Path -LiteralPath $jwtPath)) {
	$bytes = New-Object byte[] 48
	[System.Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
	$secret = [Convert]::ToBase64String($bytes)
	$secureSecret = ConvertTo-SecureString $secret -AsPlainText -Force
	[System.Management.Automation.PSCredential]::new('E2E_JWT_SECRET', $secureSecret) |
		Export-Clixml -LiteralPath $jwtPath
}
$jwtCredential = Import-Clixml -LiteralPath $jwtPath
if ($jwtCredential -isnot [System.Management.Automation.PSCredential] -or
		$jwtCredential.UserName -ne 'E2E_JWT_SECRET') {
	throw 'The protected E2E JWT secret is invalid.'
}
$jwtSecret = $jwtCredential.GetNetworkCredential().Password
try {
	$decodedJwtSecret = [Convert]::FromBase64String($jwtSecret)
} catch {
	throw 'The protected E2E JWT secret must be valid Base64.'
}
if ($decodedJwtSecret.Length -lt 32) {
	throw 'The protected E2E JWT secret must decode to at least 32 bytes.'
}

$jdk = Get-ChildItem -LiteralPath (Join-Path $env:USERPROFILE '.jdks') -Directory -ErrorAction SilentlyContinue |
	Where-Object Name -Like 'openjdk-27*' |
	Select-Object -First 1
if ($jdk) {
	$env:JAVA_HOME = $jdk.FullName
	$env:PATH = (Join-Path $env:JAVA_HOME 'bin') + ';' + $env:PATH
}

$env:SPRING_PROFILES_ACTIVE = 'e2e'
$env:E2E_DATABASE_NAME = 'smartboarding_selenium_test'
$env:MONGODB_URI = 'mongodb://127.0.0.1:27017/smartboarding_selenium_test'
$env:JWT_SECRET = $jwtSecret
$env:ADMIN_PROVISIONING_KEY = $adminCredential.GetNetworkCredential().Password
$env:FRONTEND_ORIGIN = 'http://localhost:5175'
$env:STRIPE_SECRET_KEY = 'sk_test_smartboarding_local_mock'
$env:STRIPE_WEBHOOK_SECRET = 'whsec_smartboarding_local_mock'
$env:SUPABASE_URL = 'http://127.0.0.1:8090'
$env:SUPABASE_SERVICE_ROLE_KEY = 'e2e-local-storage-mock-key'
$env:GROQ_API_KEY = 'e2e-local-groq-mock-key'
$env:GROQ_API_URL = 'http://127.0.0.1:8090/openai/v1/chat/completions'

Push-Location $backendRoot
try {
	& .\mvnw.cmd -DskipTests spring-boot:run
} finally {
	Pop-Location
}
