@echo off
echo Starting Gacha Web Game Microservices...
echo.

set BASE_DIR=%~dp0

echo 0. Starting Redis Server...
start "Redis Server" cmd /k "redis-server"
timeout /t 5 /nobreak >nul

@REM echo 1. Starting RabbitMQ Server...
@REM start "RabbitMQ Server" cmd /k "rabbitmq-server"
@REM timeout /t 10 /nobreak >nul

echo 2. Starting Eureka Server...
start "Eureka Server" cmd /k "cd /d %BASE_DIR%eureka-server && mvn spring-boot:run"
timeout /t 15 /nobreak >nul

echo 3. Starting Gateway Service...
start "Gateway Service" cmd /k "cd /d %BASE_DIR%gateway && mvn spring-boot:run"
timeout /t 15 /nobreak >nul

echo 4. Starting AI Service...           
start "AI Service" cmd /k "cd /d %BASE_DIR%ai-service && mvn spring-boot:run"
timeout /t 15 /nobreak >nul               

echo 5. Starting Auth Service...
start "Auth Service" cmd /k "cd /d %BASE_DIR%auth-service && mvn spring-boot:run"
timeout /t 15 /nobreak >nul

echo 6. Starting Bag Service...
start "Bag Service" cmd /k "cd /d %BASE_DIR%bag-service && mvn spring-boot:run"
timeout /t 10 /nobreak >nul

echo 7. Starting System Service...
start "System Service" cmd /k "cd /d %BASE_DIR%system-service && mvn spring-boot:run"
timeout /t 10 /nobreak >nul

echo 8. Starting Nginx Server...
start "Nginx Server" cmd /k "cd /d %NGINX_HOME% && nginx.exe -c %BASE_DIR%..\deploy\nginx\nginx.conf"

echo.
echo All services are starting...
echo Redis: http://localhost:6379
@REM echo RabbitMQ: http://localhost:5672
echo Eureka Server: http://localhost:8761
echo Gateway: http://localhost:8080
echo Auth Service: http://localhost:8081
echo AI Service: http://localhost:8084   
echo Bag Service: http://localhost:8082
echo System Service: http://localhost:8083
echo Nginx: http://localhost
