@echo off
rem ODG: cift tiklayin. Veritabanini kurar, demo verilerini yukler, siteyi acar.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0baslat.ps1"
if errorlevel 1 pause
