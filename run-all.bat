@echo off
echo ===================================================
echo ⚡ SentinelGateway — Amazon Black Friday Scale Stack
echo ===================================================
echo.

echo [1/3] Starting Upstream Docker Backend (Port 8081)...
docker-compose up -d
if %errorlevel% neq 0 (
    echo [ERROR] Failed to start Docker Compose. Make sure Docker Desktop is running!
)

echo.
echo [2/3] Launching Spring Boot API Gateway (Port 8080)...
start "Sentinel Gateway (Port 8080)" cmd /k ".\mvnw.cmd spring-boot:run"

echo.
echo [3/3] Launching Angular Dashboard UI (Port 4200)...
start "Sentinel UI Dashboard (Port 4200)" cmd /k "cd sentinel-ui && npm start"

echo.
echo ===================================================
echo ✅ All services launched!
echo.
echo 🌐 Angular Dashboard UI:  http://localhost:4200
echo ⚡ API Gateway:            http://localhost:8080
echo 📦 Upstream Backend:        http://localhost:8081
echo.
echo 🧪 To run Amazon Black Friday k6 Load Test:
echo    k6 run k6/load_test.js
echo ===================================================
