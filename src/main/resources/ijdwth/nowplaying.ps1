# Читает из Windows, что сейчас играет в плеере (то же, что показывает всплывашка громкости).
# Ничего не меняет и никуда не отправляет: печатает строку в игру и сохраняет обложку во временную папку.
param([string]$dir, [int]$parent, [string]$match = 'spotify|soundcloud')
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [Text.Encoding]::UTF8
Add-Type -AssemblyName System.Runtime.WindowsRuntime
Add-Type -AssemblyName System.Drawing
$Manager = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
$Props = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType = WindowsRuntime]
$Stream = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime]
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
    $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Await($op, $type) {
    $task = $asTask.MakeGenericMethod($type).Invoke($null, @($op))
    if (-not $task.Wait(3000)) { throw 'timeout' }
    $task.Result
}
# обычный вызов PowerShell не видит WinRT-поток, поэтому метод берём через reflection
$asStream = ([System.IO.WindowsRuntimeStreamExtensions].GetMethods() | Where-Object {
    $_.Name -eq 'AsStreamForRead' -and $_.GetParameters().Count -eq 1 })[0]
function B64($text) { [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes([string]$text)) }

$manager = Await ($Manager::RequestAsync()) $Manager
$last = ''; $cover = ''; $tries = 0; $number = 0
while ($true) {
    if (-not (Get-Process -Id $parent -ErrorAction SilentlyContinue)) { exit }
    try {
        $found = @($manager.GetSessions() | Where-Object { $_.SourceAppUserModelId -match $match })
        $session = $found | Where-Object { $_.GetPlaybackInfo().PlaybackStatus -eq 'Playing' } | Select-Object -First 1
        if (-not $session) { $session = $found | Select-Object -First 1 }
        if (-not $session) {
            [Console]::WriteLine('none')
        } else {
            $p = Await ($session.TryGetMediaPropertiesAsync()) $Props
            $key = "$($p.Artist)|$($p.Title)"
            if ($key -ne $last) { $last = $key; $cover = ''; $tries = 0 }
            if (-not $cover -and $tries -lt 6 -and $p.Thumbnail) {
                $tries++
                try {
                    $random = Await ($p.Thumbnail.OpenReadAsync()) $Stream
                    $net = $asStream.Invoke($null, @($random))
                    $image = [System.Drawing.Image]::FromStream($net)
                    $bitmap = New-Object System.Drawing.Bitmap 96, 96
                    $g = [System.Drawing.Graphics]::FromImage($bitmap)
                    $g.InterpolationMode = 'HighQualityBicubic'
                    $g.DrawImage($image, 0, 0, 96, 96)
                    $number = ($number + 1) % 4
                    $path = Join-Path $dir "ijdwth_cover_$number.png"
                    $bitmap.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
                    $cover = $path
                    $g.Dispose(); $bitmap.Dispose(); $image.Dispose(); $net.Dispose()
                } catch { [Console]::Error.WriteLine("cover: $_") }
            }
            $playing = [int]($session.GetPlaybackInfo().PlaybackStatus -eq 'Playing')
            $t = $session.GetTimelineProperties()
            [Console]::WriteLine("track`t$(B64 $p.Title)`t$(B64 $p.Artist)`t$playing`t$([int]$t.Position.TotalSeconds)`t$([int]$t.EndTime.TotalSeconds)`t$(B64 $cover)")
        }
    } catch { [Console]::Error.WriteLine("$_"); [Console]::WriteLine('none') }
    Start-Sleep -Milliseconds 1000
}
