@echo off
chcp 65001 >nul
echo ====================================================
echo   Dang bien dich skil1.jar
echo   Yeu cau: JDK 21 + Apache Maven
echo ====================================================
echo.
where mvn >nul 2>nul
if errorlevel 1 (
    echo [LOI] Khong tim thay Maven (mvn).
    echo Vui long cai JDK 21 va Maven, hoac upload thu muc nay len GitHub
    echo de GitHub Actions tu dong build file .jar cho ban!
    pause
    exit /b 1
)
call mvn clean package
if errorlevel 1 (
    echo.
    echo [LOI] Bien dich that bai! Hay kiem tra thong bao loi phia tren.
    echo Goi y: Neu Paper API bao khong tim thay version, hay mo pom.xml
    echo va doi paper.api.version thanh 1.21.4-R0.1-SNAPSHOT hoac ban tuong ung.
    pause
    exit /b 1
)
echo.
echo [THANH CONG] Da tao file: target\skil1.jar
echo Hay chep file nay vao thu muc plugins/ cua server Paper 1.21.11!
pause
