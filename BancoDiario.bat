@echo off
chcp 65001 >nul
cd /d "%~dp0"
title Banco Diario - Gestor Unificado de Microservicios

if /i "%~1"=="iniciar" goto INICIAR
if /i "%~1"=="detener" goto DETENER
if /i "%~1"=="compilar" goto COMPILAR

:MENU
cls
echo ============================================================
echo        BANCO DIARIO - GESTOR UNIFICADO (MICROSERVICIOS)
echo ============================================================
echo.
echo   [1] Iniciar sistema completo (BD + 4 servicios + Navegador)
echo   [2] Detener todos los servicios (puertos 8080-8083)
echo   [3] Compilar y restaurar dependencias (Maven / Java)
echo   [4] Cargar datos iniciales (MongoDB)
echo   [0] Salir
echo.
set /p OP="Seleccione una opcion [1-4, 0]: "
if "%OP%"=="1" goto INICIAR
if "%OP%"=="2" goto DETENER
if "%OP%"=="3" goto COMPILAR
if "%OP%"=="4" goto CARGAR_BD
if "%OP%"=="0" goto SALIR
goto MENU

:INICIAR
echo.
set NECESITA_COMPILAR=0
if not exist "ms-usuarios-kyc\target\lib" set NECESITA_COMPILAR=1
if not exist "ms-prestamos-pagos\target\lib" set NECESITA_COMPILAR=1
if not exist "ms-soporte-interacciones\target\lib" set NECESITA_COMPILAR=1
if not exist "ms-usuarios-kyc\target\classes\co\edu\uac\msusuarioskyc\app\Main.class" set NECESITA_COMPILAR=1
if not exist "ms-prestamos-pagos\target\classes\co\edu\uac\msprestamospagos\app\Main.class" set NECESITA_COMPILAR=1
if not exist "ms-soporte-interacciones\target\classes\co\edu\uac\mssoporte\app\Main.class" set NECESITA_COMPILAR=1

if "%NECESITA_COMPILAR%"=="1" (
    echo [0/4] Faltan compilados o librerias. Construyendo proyecto automaticamente...
    call :COMPILAR_SILENCIOSO
    echo.
)

echo [1/4] Verificando motores de base de datos...
netstat -ano | findstr ":3306 " | findstr "LISTENING" >nul || net start MySQL80 >nul 2>&1
netstat -ano | findstr ":27017 " | findstr "LISTENING" >nul || net start MongoDB >nul 2>&1

echo [2/4] Liberando puertos previos (8080-8083)...
call :MATAR_PUERTOS

echo [3/4] Levantando microservicios y Frontend SPA...
start "MS1 - Usuarios y KYC (8081)" /min cmd /c java -Dfile.encoding=UTF-8 -cp "ms-usuarios-kyc\target\classes;ms-usuarios-kyc\target\lib\*" co.edu.uac.msusuarioskyc.app.Main 8081
start "MS2 - Prestamos y Pagos (8082)" /min cmd /c java -Dfile.encoding=UTF-8 -cp "ms-prestamos-pagos\target\classes;ms-prestamos-pagos\target\lib\*" co.edu.uac.msprestamospagos.app.Main 8082
start "MS3 - Soporte y PQR (8083)" /min cmd /c java -Dfile.encoding=UTF-8 -cp "ms-soporte-interacciones\target\classes;ms-soporte-interacciones\target\lib\*" co.edu.uac.mssoporte.app.Main 8083
start "Frontend SPA (8080)" /min cmd /c py -c "import functools,http.server,os,socketserver; d=os.path.join(os.getcwd(),'src','main','webapp'); S=type('S',(socketserver.TCPServer,),{'allow_reuse_address':True}); H=type('H',(http.server.SimpleHTTPRequestHandler,),{'guess_type':lambda s,p:(lambda t:t+'; charset=utf-8' if t.startswith('text/') or t in('application/javascript','application/json') else t)(http.server.SimpleHTTPRequestHandler.guess_type(s,p)),'log_message':lambda *a:None}); S(('',8080),functools.partial(H,directory=d)).serve_forever()"

timeout /t 3 /nobreak >nul
echo [4/4] Puertos en escucha:
netstat -ano | findstr "8080 8081 8082 8083" | findstr "LISTENING"
start "" "http://localhost:8080"
echo.
echo Sistema operativo en http://localhost:8080
pause
goto MENU

:DETENER
echo.
call :MATAR_PUERTOS
echo Todos los servicios (8080-8083) fueron detenidos.
pause
goto MENU

:COMPILAR
echo.
echo Compilando y verificando dependencias de los 3 microservicios...
call :COMPILAR_SILENCIOSO
echo.
pause
goto MENU

:CARGAR_BD
echo.
echo Cargando colecciones semilla en MongoDB (bd_soporte)...
py -c "import subprocess; [subprocess.run(['mongoimport','--db','bd_soporte','--collection',c,'--file',f'db/mongo/seed/{c}.json','--jsonArray','--drop'],check=False) for c in ['pqr','calificaciones','notificaciones']]"
echo.
echo Para MySQL, ejecuta db\mysql\schema.sql y db\mysql\seed.sql desde MySQL Workbench o CLI.
pause
goto MENU

:SALIR
netstat -ano | findstr "8080 8081 8082 8083" | findstr "LISTENING" >nul
if errorlevel 1 exit /b
echo.
set /p DET="Hay servicios activos (puertos 8080-8083). Desea detenerlos antes de salir? [S/N]: "
if /i "%DET%"=="S" (
    call :MATAR_PUERTOS
    echo Servicios detenidos correctamente.
    timeout /t 2 /nobreak >nul
)
exit /b

:COMPILAR_SILENCIOSO
py -c "import glob,os,subprocess; mvn=r'.maven\apache-maven-3.9.9\bin\mvn.cmd' if os.path.exists(r'.maven\apache-maven-3.9.9\bin\mvn.cmd') else 'mvn'; [ (subprocess.run([mvn,'-f',f'{m}/pom.xml','compile','dependency:copy-dependencies','-DoutputDirectory=target/lib'],check=True) if not glob.glob(os.path.join(m,'target','lib','*.jar')) else (os.makedirs(os.path.join(m,'target','classes'),exist_ok=True), subprocess.run(['javac','-encoding','UTF-8','-cp',';'.join(glob.glob(os.path.join(m,'target','lib','*.jar'))),'-d',os.path.join(m,'target','classes')]+glob.glob(os.path.join(m,'src','main','java','**','*.java'),recursive=True),check=True)), print('[OK]',m)) for m in ['ms-usuarios-kyc','ms-prestamos-pagos','ms-soporte-interacciones'] ]"
exit /b

:MATAR_PUERTOS
for %%P in (8080 8081 8082 8083) do (
    for /f "tokens=5" %%A in ('netstat -ano ^| findstr ":%%P " ^| findstr "LISTENING"') do (
        taskkill /F /PID %%A >nul 2>&1
    )
)
exit /b