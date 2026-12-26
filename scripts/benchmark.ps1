param(
    [string]$BaseUrl = "http://localhost:8080",
    [int]$WarmupRequests = 5,
    [int]$MeasuredRequests = 60
)

$uri = "$BaseUrl/api/products/search?q=&page=0&size=20"
for ($i = 0; $i -lt $WarmupRequests; $i++) {
    Invoke-RestMethod -Uri $uri -Method Get | Out-Null
}

$times = @()
for ($i = 0; $i -lt $MeasuredRequests; $i++) {
    $timer = [System.Diagnostics.Stopwatch]::StartNew()
    Invoke-RestMethod -Uri $uri -Method Get | Out-Null
    $timer.Stop()
    $times += $timer.Elapsed.TotalMilliseconds
}

$sorted = @($times | Sort-Object)
$p50 = $sorted[[Math]::Ceiling($MeasuredRequests * 0.50) - 1]
$p95 = $sorted[[Math]::Ceiling($MeasuredRequests * 0.95) - 1]
$maximum = $sorted[$MeasuredRequests - 1]
Write-Output ("requests={0} p50_ms={1:N1} p95_ms={2:N1} max_ms={3:N1}" -f `
    $MeasuredRequests, $p50, $p95, $maximum)
