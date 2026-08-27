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

echo 1. Starting Nacos Server (Docker)...
start "Nacos Server" cmd /k "docker run --name nacos -p 8848:8848 -p 9848:9848 -e MODE=standalone -e NACOS_AUTH_ENABLE=false nacos/nacos-server:v2.4.3"
timeout /t 30 /nobreak >nul

echo 2. Starting Gateway Service...
start "Gateway Service" cmd /k "cd /d %BASE_DIR%gateway && mvn spring-boot:run -Dspring-boot.run.profiles=local"
timeout /t 15 /nobreak >nul
            

echo 3. Starting Auth Service...
start "Auth Service" cmd /k "cd /d %BASE_DIR%auth-service && mvn spring-boot:run -Dspring-boot.run.profiles=local"
timeout /t 15 /nobreak >nul

echo 4. Starting Bag Service...
start "Bag Service" cmd /k "cd /d %BASE_DIR%bag-service && mvn spring-boot:run -Dspring-boot.run.profiles=local"
timeout /t 10 /nobreak >nul

echo 5. Starting System Service...
start "System Service" cmd /k "cd /d %BASE_DIR%system-service && mvn spring-boot:run -Dspring-boot.run.profiles=local"
timeout /t 10 /nobreak >nul

echo 6. Starting Nginx Server...
start "Nginx Server" cmd /k "cd /d %NGINX_HOME% && nginx.exe -c %BASE_DIR%..\deploy\nginx\nginx.conf"

echo.
echo All services are starting...
echo Redis: http://localhost:6379
@REM echo RabbitMQ: http://localhost:5672
echo Nacos Console: http://localhost:8848/nacos
echo Gateway: http://localhost:8080
echo Auth Service: http://localhost:8081
echo Bag Service: http://localhost:8082
echo System Service: http://localhost:8083
echo Nginx: http://localhost
