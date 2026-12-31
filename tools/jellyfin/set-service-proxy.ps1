#Requires -RunAsAdministrator
[CmdletBinding()]
param([string]$Proxy = 'http://127.0.0.1:7890', [switch]$Remove)
$ErrorActionPreference = 'Stop'
$serviceKey = 'HKLM:\SYSTEM\CurrentControlSet\Services\JellyfinServer\Parameters'
$existing = @((Get-ItemProperty -LiteralPath $serviceKey).AppEnvironmentExtra)
$retained = @($existing | Where-Object { $_ -and $_ -notmatch '^(HTTP_PROXY|HTTPS_PROXY|NO_PROXY)=' })
if (!$Remove) {
    $uri = [Uri]$Proxy
    if ($uri.Scheme -notin @('http', 'https') -or !$uri.IsLoopback) { throw 'Use a local HTTP proxy URL.' }
    $retained += @("HTTP_PROXY=$Proxy", "HTTPS_PROXY=$Proxy", 'NO_PROXY=localhost,127.0.0.1,::1,10.0.2.2')
}
if ($retained.Count) { New-ItemProperty -LiteralPath $serviceKey -Name AppEnvironmentExtra -PropertyType MultiString -Value $retained -Force | Out-Null }
else { Remove-ItemProperty -LiteralPath $serviceKey -Name AppEnvironmentExtra -ErrorAction SilentlyContinue }
Restart-Service -Name JellyfinServer
Write-Output 'Updated only JellyfinServer proxy environment and restarted the test service.'
