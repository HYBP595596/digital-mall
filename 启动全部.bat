@echo off
chcp 65001 >nul
setlocal EnableDelayedExpansion

set "BASE=%~dp0"
set "BACKEND=%BASE%biyesheji-backend"
set "FRONTEND=%BASE%biyesheji-frontend"
set "JAR=%BACKEND%\target\biyesheji-backend-0.0.1-SNAPSHOT.jar"

echo.
echo ==================================================
echo    Digital Mall  One-Click Start
echo --------------------------------------------------
echo    Backend : http://localhost:8081
echo    Frontend: http://localhost:8080
echo    API Doc : http://localhost:8081/doc.html
echo ==================================================
echo.

REM ---------- 1. Backend ----------
netstat -ano | findstr ":8081" | findstr "LISTENING" >nul 2>&1
if not errorlevel 1 (
    echo [backend] port 8081 already in use - skip start
    goto WAIT_READY
)

if not exist "%JAR%" (
    echo [backend] jar not found. Build it first:
    echo           cd biyesheji-backend
    echo           mvn clean package -DskipTests
    echo.
    pause
    exit /b 1
)

echo [backend] starting ...
start "digital-mall-backend" /d "%BACKEND%" cmd /k java -Dfile.encoding=UTF-8 -jar "%JAR%"

:WAIT_READY
echo [backend] waiting for port 8081 ...
set /a RETRY=0
:WAIT_LOOP
timeout /t 2 /nobreak >nul
netstat -ano | findstr ":8081" | findstr "LISTENING" >nul 2>&1
if not errorlevel 1 goto BACKEND_READY
set /a RETRY+=1
if %RETRY% LSS 20 goto WAIT_LOOP
echo [backend] WARN: not ready in 40s - check the backend window for errors
goto START_FRONTEND

:BACKEND_READY
echo [backend] ready on 8081

:START_FRONTEND
REM ---------- 2. Frontend ----------
echo [frontend] starting ...
start "digital-mall-frontend" /d "%FRONTEND%" cmd /k npm run dev

echo.
echo Two windows opened.
echo Open in browser:  http://localhost:8080
echo Login:            admin / 123456
echo.
echo Close the two cmd windows to stop the services.
echo.
pause
