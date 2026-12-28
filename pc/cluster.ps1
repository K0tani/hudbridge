# Приборка понарошку: показывает, что прислал HudBridge. Выход: Ctrl+C
$port = 47111
[Console]::OutputEncoding = [Text.Encoding]::UTF8
Write-Host 'Адрес для HudBridge (берите тот, что начинается как у телефона):'
Get-NetIPAddress -AddressFamily IPv4 | Where-Object { $_.IPAddress -notlike '127.*' -and $_.IPAddress -notlike '169.254.*' } |
    ForEach-Object { Write-Host ('  ' + $_.IPAddress + '   ' + $_.InterfaceAlias) }
$server = New-Object Net.Sockets.TcpListener ([Net.IPAddress]::Any), $port
$server.Start()
Write-Host 'Жду телефон...'
$last = $null; $phone = $null; $buf = ''; $data = New-Object byte[] 4096; $answer = Get-Date
$utf = [Text.Encoding]::UTF8.GetDecoder()
try {
    while ($true) {
        if ($server.Pending()) {
            if ($phone) { $phone.Close() }
            $phone = $server.AcceptTcpClient(); $buf = ''; $utf.Reset()
            Write-Host 'Телефон подключился'
        }
        if (-not $phone) { Start-Sleep -Milliseconds 100; continue }
        try {
            $stream = $phone.GetStream()
            while ($stream.DataAvailable) {
                $n = $stream.Read($data, 0, $data.Length)
                if ($n -le 0) { break }
                $chars = New-Object char[] ($n + 4)
                $k = $utf.GetChars($data, 0, $n, $chars, 0)
                $buf += New-Object string ($chars, 0, $k)
            }
            if (((Get-Date) - $answer).TotalSeconds -ge 1) {
                $answer = Get-Date
                $reply = [Text.Encoding]::ASCII.GetBytes("HB1;7;1`n")
                $stream.Write($reply, 0, $reply.Length)
            }
        } catch { Write-Host 'Телефон отключился'; $phone.Close(); $phone = $null; continue }
        $i = $buf.IndexOf("`n")
        if ($i -lt 0) { Start-Sleep -Milliseconds 50; continue }
        $p = $buf.Substring(0, $i).Trim().Split(';')
        $buf = $buf.Substring($i + 1)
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
} finally { if ($phone) { $phone.Close() }; $server.Stop() }
