$stamp = Get-Date -Format 'dd.MM.yyyy'
$dir = 'C:\Backups'
if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir | Out-Null }
$file = Join-Path $dir "it_service_$stamp.dump"

$sw = [System.Diagnostics.Stopwatch]::StartNew()
& pg_dump -U postgres -F c -f $file it_service_db
$sw.Stop()

if ($LASTEXITCODE -eq 0) {
  $size = [math]::Round((Get-Item $file).Length / 1MB, 2)
  $duration = [math]::Round($sw.Elapsed.TotalSeconds, 2)
  psql -U postgres -d it_service_db -c "INSERT INTO backup_log(file_name, size_mb, duration_sec, status) VALUES ('$file', $size, $duration, 'успешно');"
} else {
  psql -U postgres -d it_service_db -c "INSERT INTO backup_log(file_name, status) VALUES ('$file', 'ошибка');"
}
