param(
	[switch]$Headless
)

if ($MyInvocation.InvocationName -ne '.') {
	throw 'Dot-source this script so the E2E variables remain in the current PowerShell session.'
}

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$credentialRoot = Join-Path $env:LOCALAPPDATA 'SmartBoardingE2E'
$manifestPath = Join-Path $credentialRoot 'fixture-manifest.json'

function Get-E2ECredential {
	param(
		[string]$FileName,
		[string]$ExpectedUserName
	)

	$path = Join-Path $credentialRoot $FileName
	if (-not (Test-Path -LiteralPath $path)) {
		throw "Missing DPAPI-protected E2E credential file: $FileName"
	}

	$credential = Import-Clixml -LiteralPath $path
	if ($credential -isnot [System.Management.Automation.PSCredential] -or
			$credential.UserName -ne $ExpectedUserName -or
			[string]::IsNullOrWhiteSpace($credential.GetNetworkCredential().Password)) {
		throw "The protected E2E credential file is invalid: $FileName"
	}
	return $credential
}

if (-not (Test-Path -LiteralPath $manifestPath)) {
	throw 'Missing E2E fixture manifest. Prepare the owner, property, room, and bed first.'
}

$manifest = Get-Content -Raw -LiteralPath $manifestPath | ConvertFrom-Json
if ($manifest.databaseName -ne 'smartboarding_selenium_test' -or
		$manifest.ownerEmail -ne 'selenium-owner@smartboarding.test' -or
		$manifest.propertyId -notmatch '^[a-fA-F0-9]{24}$' -or
		[string]::IsNullOrWhiteSpace($manifest.propertyName) -or
		[string]::IsNullOrWhiteSpace($manifest.propertyKeyword) -or
		[string]::IsNullOrWhiteSpace($manifest.roomNumber) -or
		[string]::IsNullOrWhiteSpace($manifest.bedNumber)) {
	throw 'The E2E fixture manifest is incomplete or targets an unexpected database.'
}

$student = Get-E2ECredential 'student-credential.xml' 'testusr-qa12021733@stu.kln.ac.lk'
$owner = Get-E2ECredential 'owner-credential.xml' 'selenium-owner@smartboarding.test'
$admin = Get-E2ECredential 'admin-credential.xml' 'selenium-admin@smartboarding.test'

$values = @{
	E2E_DATABASE_NAME = 'smartboarding_selenium_test'
	SELENIUM_E2E_ENABLED = 'true'
	FRONTEND_URL = 'http://localhost:5175'
	BROWSER = 'chrome'
	HEADLESS = if ($Headless) { 'true' } else { 'false' }
	EXPLICIT_WAIT_SECONDS = '10'
	E2E_STUDENT_EMAIL = $student.UserName
	E2E_STUDENT_PASSWORD = $student.GetNetworkCredential().Password
	E2E_OWNER_EMAIL = $owner.UserName
	E2E_OWNER_PASSWORD = $owner.GetNetworkCredential().Password
	E2E_ADMIN_EMAIL = $admin.UserName
	E2E_ADMIN_PASSWORD = $admin.GetNetworkCredential().Password
	E2E_PROPERTY_ID = $manifest.propertyId
	E2E_PROPERTY_NAME = $manifest.propertyName
	E2E_PROPERTY_KEYWORD = $manifest.propertyKeyword
	E2E_ROOM_NUMBER = $manifest.roomNumber
	E2E_BED_NUMBER = [string]$manifest.bedNumber
}

foreach ($entry in $values.GetEnumerator()) {
	$environmentPath = "Env:$($entry.Key)"
	Set-Item -LiteralPath $environmentPath -Value ([string]$entry.Value)
	if ((Get-Item -LiteralPath $environmentPath).Value -cne [string]$entry.Value) {
		throw "Failed to export required E2E variable $($entry.Key) to this PowerShell process."
	}
}

Write-Output 'Loaded Selenium E2E variables; passwords remain DPAPI-protected at rest.'
Write-Output "Database: $env:E2E_DATABASE_NAME; frontend: $env:FRONTEND_URL; browser: $env:BROWSER."
Write-Output "Synthetic accounts and fixture IDs loaded for this PowerShell process only."
