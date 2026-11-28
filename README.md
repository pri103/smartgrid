# GridPulse Energy Analytics — Smart Grid Microservices Platform

IoT smart-meter monitoring platform built with **Java 25**, **Spring Boot 4.1.1**, **Spring Cloud 2025.1.3**, **WAR packaging**, **PostgreSQL**, **Spring Data JPA**, **Eureka**, **Spring Cloud Gateway MVC**, **OpenFeign + Resilience4j**, **JWT + Spring Security**, **Actuator**, and **OpenAPI/Swagger**.

---

## 1. Architecture & Ports Matrix

| Startup Order | Module | App Name (`spring.application.name`) | Port | Database Tables (`smartgrid`) | Purpose |
| :---: | :--- | :--- | :---: | :--- | :--- |
| **1** | `EurekaServer` | `EUREKA-SERVER` | `9000` | — | Service Discovery & Registry (`http://localhost:9000`) |
| **2** | `AuthService` | `AUTH-SERVICE` | `8081` | `users` | Registration, Login, BCrypt, JWT Issuance, User RBAC |
| **3** | `MeterService` | `METER-SERVICE` | `8082` | `meters`, `meter_readings` | Smart Meter CRUD, Ownership, `Meter 1 -> N MeterReading` |
| **4** | `UsageService` | `USAGE-SERVICE` | `8083` | `usage_records` | Usage Ingestion (validates meter via Eureka), Reports |
| **5** | `AlertService` | `ALERT-SERVICE` | `8084` | `alerts`, `threshold_configs` | Anomaly Alerts, Resolution Workflow, Threshold Config |
| **6** | `ApiGateway` | `API-GATEWAY` | `8000` | — | `lb://` Routing, Centralized JWT/RBAC Filter, CORS, Swagger |

---

## 2. Prerequisites

- **JDK 25** (`C:\Program Files\Java\jdk-25.0.4.1`)
- **PostgreSQL** running on `localhost:5432` with database `smartgrid` (credentials configured in each service's `application.properties`)

Create the database if it does not exist:
```sql
CREATE DATABASE smartgrid;
```

---

## 3. Build WAR Packages & Run

Build all modules into `.war` files (`target/*.war`):
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25.0.4.1"
foreach ($svc in @("EurekaServer","AuthService","MeterService","UsageService","AlertService","ApiGateway")) {
    & ".\$svc\mvnw.cmd" -f ".\$svc\pom.xml" clean package -DskipTests
}
```

Start in the recommended order (each in its own terminal, using `spring-boot:run` or `java -jar <service>/target/*.war`):
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25.0.4.1"
.\EurekaServer\mvnw.cmd -f .\EurekaServer\pom.xml spring-boot:run
.\AuthService\mvnw.cmd  -f .\AuthService\pom.xml  spring-boot:run
.\MeterService\mvnw.cmd -f .\MeterService\pom.xml spring-boot:run
.\UsageService\mvnw.cmd -f .\UsageService\pom.xml spring-boot:run
.\AlertService\mvnw.cmd -f .\AlertService\pom.xml spring-boot:run
.\ApiGateway\mvnw.cmd   -f .\ApiGateway\pom.xml   spring-boot:run
```

To demonstrate **Load Balancing**, launch a second `MeterService` instance on port `8092`:
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25.0.4.1"
.\MeterService\mvnw.cmd -f .\MeterService\pom.xml spring-boot:run "-Dspring-boot.run.arguments=--server.port=8092"
```

---

## 4. Seeded Demo Accounts

| Username | Password | Role |
| :--- | :--- | :--- |
| `faculty_admin` | `admin123` | `ADMIN` |
| `facility_mgr` | `manager123` | `FACILITY_MANAGER` |
| `student_user` | `password123` | `USER` |
| `priya` | `password123` | `USER` |
| `rahul` | `password123` | `USER` |

---

## 5. Key Endpoints & Sample Requests (via Gateway `http://localhost:8000`)

- **Eureka Dashboard:** `http://localhost:9000`
- **Aggregated Swagger UI:** `http://localhost:8000/swagger-ui.html`
- **Actuator Health:** `http://localhost:8000/actuator/health` (and `:8081..:8084/actuator/health`)
- **Postman Collection:** [GridPulse_Review1_Postman_Collection.json](./GridPulse_Review1_Postman_Collection.json)

```bash
# 1. Login as ADMIN
curl -s -X POST http://localhost:8000/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"faculty_admin","password":"admin123"}'

# 2. Register a Smart Meter (ADMIN only -> 201 Created)
curl -i -X POST http://localhost:8000/meters \
  -H "Authorization: Bearer <ADMIN_JWT>" \
  -H "Content-Type: application/json" \
  -d '{"meterNumber":"M601","location":"Substation Gamma","owner":"GridPulse","status":"ACTIVE","threshold":50.0}'

# 3. Log Usage Reading exceeding threshold (201 Created + auto-creates Alert)
curl -i -X POST http://localhost:8000/usage \
  -H "Authorization: Bearer <ADMIN_JWT>" \
  -H "Content-Type: application/json" \
  -d '{"meterId":1,"consumption":88.4}'

# 4. Query Usage Report & Time Range
curl -s "http://localhost:8000/usage/1/summary" -H "Authorization: Bearer <ADMIN_JWT>"
curl -s "http://localhost:8000/usage/1?from=2025-01-01T00:00:00&to=2027-01-01T00:00:00" -H "Authorization: Bearer <ADMIN_JWT>"

# 5. Update Alert Threshold Config (ADMIN or FACILITY_MANAGER) & Resolve Alert
curl -i -X PUT http://localhost:8000/alerts/thresholds/1 \
  -H "Authorization: Bearer <MANAGER_JWT>" \
  -H "Content-Type: application/json" \
  -d '{"maxConsumptionKwh":65.0}'

curl -i -X PUT http://localhost:8000/alerts/1/resolve \
  -H "Authorization: Bearer <ADMIN_JWT>" \
  -H "Content-Type: application/json" \
  -d '{"resolutionNotes":"Feeder balanced"}'
```
