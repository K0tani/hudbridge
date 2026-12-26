# Приборка понарошку: показывает, что прислал HudBridge. Выход: Ctrl+C
$port = 47111
[Console]::OutputEncoding = [Text.Encoding]::UTF8
Write-Host 'Адрес для HudBridge (берите тот, что начинается как у телефона):'
Get-NetIPAddress -AddressFamily IPv4 | Where-Object { $_.IPAddress -notlike '127.*' -and $_.IPAddress -notlike '169.254.*' } |
    ForEach-Object { Write-Host ('  ' + $_.IPAddress + '   ' + $_.InterfaceAlias) }
$udp = New-Object Net.Sockets.UdpClient $port
$from = New-Object Net.IPEndPoint ([Net.IPAddress]::Any), 0
Write-Host 'Жду телефон...'
$last = $null
try {
    while ($true) {
        if ($udp.Available -eq 0) { Start-Sleep -Milliseconds 50; continue }
        $p = [Text.Encoding]::UTF8.GetString($udp.Receive([ref]$from)).Trim().Split(';')
        if ($p.Count -lt 6 -or $p[0] -ne 'HB1') { continue }
        $text = '(пусто)'
        if ($p[2] -eq 'G') { $text = '(HUD Speed ищет GPS)' }
        if ($p[2] -eq 'A') {
            $text = $p[5]
            if ($text -eq '') { $text = 'Внимание' }
            $m = [int]$p[4]
            if ($m -ge 0) {
                $step = 50
                if ($m -ge 75) { $step = [Math]::Max(100, [int][Math]::Floor(($m + 50) / 100) * 100) }
                $text = $text + ' ' + $step + ' м'
            }
        }
        if ($text -ne $last) { Write-Host ((Get-Date -Format 'HH:mm:ss') + '   ' + $text); $last = $text }
    }
} finally { $udp.Close() }
