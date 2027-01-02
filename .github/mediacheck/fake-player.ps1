# Поддельный плеер для проверки: объявляет Windows, что играет трек с обложкой.
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Runtime.WindowsRuntime
Add-Type -AssemblyName System.Drawing
$png = Join-Path $env:TEMP 'fake_cover.png'
$bitmap = New-Object System.Drawing.Bitmap 200, 200
[System.Drawing.Graphics]::FromImage($bitmap).Clear([System.Drawing.Color]::Orange)
$bitmap.Save($png, [System.Drawing.Imaging.ImageFormat]::Png)
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
    $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
$FileType = [Windows.Storage.StorageFile, Windows.Storage, ContentType = WindowsRuntime]
$task = $asTask.MakeGenericMethod($FileType).Invoke($null, @($FileType::GetFileFromPathAsync($png)))
$task.Wait()
$null = [Windows.Storage.Streams.RandomAccessStreamReference, Windows.Storage.Streams, ContentType = WindowsRuntime]
$player = [Windows.Media.Playback.MediaPlayer, Windows.Media.Playback, ContentType = WindowsRuntime]::new()
$player.CommandManager.IsEnabled = $false
$smtc = $player.SystemMediaTransportControls
$smtc.IsEnabled = $true
$smtc.IsPlayEnabled = $true
$smtc.IsPauseEnabled = $true
$u = $smtc.DisplayUpdater
$u.Type = [Windows.Media.MediaPlaybackType, Windows.Media, ContentType = WindowsRuntime]::Music
$u.MusicProperties.Title = 'Тестовая песня'
$u.MusicProperties.Artist = 'Test Artist'
$u.Thumbnail = [Windows.Storage.Streams.RandomAccessStreamReference]::CreateFromFile($task.Result)
$u.Update()
$smtc.PlaybackStatus = [Windows.Media.MediaPlaybackStatus, Windows.Media, ContentType = WindowsRuntime]::Playing
Write-Output 'fake player ready'
Start-Sleep -Seconds 90
