@echo off
rem Lance l'instance MySQL dédiée de l'application (port 3307, données dans ..\mysql-data)
cd /d %~dp0
if not exist "..\mysql-data\mysql" (
  echo Initialisation du répertoire de données...
  "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqld.exe" --initialize-insecure --datadir="%~dp0..\mysql-data" --console
)
start "MySQL hotel (3307)" "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqld.exe" --datadir="%~dp0..\mysql-data" --port=3307 --mysqlx=OFF --console
