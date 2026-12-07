@echo off
cd /d %~dp0
java -cp "classes;lib\mysql-connector-j-8.4.0.jar" hotel.web.ServeurWeb
