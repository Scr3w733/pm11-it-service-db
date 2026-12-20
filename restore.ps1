param(
  [Parameter(Mandatory=$true)][string]$BackupFile,
  [string]$TargetDb = 'it_service_db_restore'
)

psql -U postgres -c "DROP DATABASE IF EXISTS $TargetDb;"
psql -U postgres -c "CREATE DATABASE $TargetDb;"
pg_restore -U postgres -d $TargetDb $BackupFile
psql -U postgres -d $TargetDb -c "SELECT count(*) AS tables_count FROM information_schema.tables WHERE table_schema = 'public';"
