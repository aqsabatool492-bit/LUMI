# LUMI — Setup Guide (Windows & Linux)

This guide covers **Phase 1** setup: installing prerequisites, creating the Oracle 19c
schema, configuring the backend, and verifying the build. Frontend setup arrives in Phase 4.

---

## 1. Prerequisites

| Tool | Version | Purpose |
|------|---------|---------|
| JDK | 17 | Compile/run Spring Boot |
| Maven | 3.8+ | Build backend |
| Oracle Database | 19c (XE or full) | Data store |
| Node.js | 20+ | Frontend (Phase 4) |
| Git | any | Version control |

---

## 2. Windows installation

### 2.1 Install JDK 17
1. Download **Oracle JDK 17** or **Eclipse Temurin 17** (adoptium.net).
2. Run the installer, enable "Set JAVA_HOME".
3. Verify in a new Command Prompt:
   ```cmd
   java -version
   ```
   Expect `openjdk version "17.x"`.

### 2.2 Install Maven
1. Download Apache Maven 3.9.x binary zip from maven.apache.org.
2. Extract to `C:\Program Files\Apache\maven`.
3. Add `C:\Program Files\Apache\maven\bin` to the **Path** environment variable.
4. Verify:
   ```cmd
   mvn -version
   ```

### 2.3 Install Oracle Database 19c (XE)
1. Download **Oracle Database 19c Express Edition** for Windows from oracle.com.
2. Run `OracleXE184_Win64.exe` and follow the wizard.
3. Set the SYS/SYSTEM password during install.
4. Verify the service is running (`services.msc` → `OracleServiceXE`).
5. Connect with SQL*Plus or SQL Developer:
   ```cmd
   sqlplus sys/<password>@//localhost:1521/XEPDB1 as sysdba
   ```

### 2.4 Create the LUMI schema user
Run in SQL*Plus as SYSDBA:
```sql
ALTER SESSION SET CONTAINER = XEPDB1;
CREATE USER lumi_user IDENTIFIED BY "LumiPass123"
  DEFAULT TABLESPACE USERS QUOTA UNLIMITED ON USERS;
GRANT CONNECT, RESOURCE, CREATE VIEW, CREATE SEQUENCE TO lumi_user;
```

### 2.5 Run the SQL scripts
```cmd
cd lumi-assistant\database
sqlplus lumi_user/LumiPass123@//localhost:1521/XEPDB1 @01_schema.sql
sqlplus lumi_user/LumiPass123@//localhost:1521/XEPDB1 @02_seed.sql
sqlplus lumi_user/LumiPass123@//localhost:1521/XEPDB1 @03_verify.sql
```
`03_verify.sql` should report **18 tables**, 2 roles, 2 users, 7 categories, 12 services.

### 2.6 Configure and build the backend
```cmd
cd lumi-assistant\backend
copy .env.example .env
```
Edit `.env`:
```
LUMI_DB_URL=jdbc:oracle:thin:@//localhost:1521/XEPDB1
LUMI_DB_USERNAME=lumi_user
LUMI_DB_PASSWORD=LumiPass123
LUMI_JWT_SECRET=<output of: openssl rand -base64 48>
```
Then:
```cmd
mvn -DskipTests package
mvn spring-boot:run
```
Open `http://localhost:8080/api/health` — expect `"status":"UP"`.

> **Note:** Spring Boot does not read `.env` automatically. Either set the variables in
> your shell/IDE run configuration, or use a tool like `spring-dotenv`. The simplest
> approach for a student demo is to set them in IntelliJ's Run Configuration → Environment
> variables, or in PowerShell:
> ```powershell
> $env:LUMI_DB_PASSWORD="LumiPass123"; $env:LUMI_JWT_SECRET="..."; mvn spring-boot:run
> ```

---

## 3. Linux installation

```bash
sudo apt update
sudo apt install -y openjdk-17-jdk maven
java -version && mvn -version
```

Oracle 19c on Linux is typically installed via Docker for student use:
```bash
docker run -d --name oracle19c -p 1521:1521 \
  -e ORACLE_PWD=OraclePass123 \
  container-registry.oracle.com/database/express:19.3.0-xe
```
Wait for the container to become healthy, then connect:
```bash
docker exec -it oracle19c sqlplus sys/OraclePass123@//localhost:1521/XEPDB1 as sysdba
```

Then follow steps 2.4–2.6 (using `cp` instead of `copy`).

---

## 4. Verify the build

```bash
cd lumi-assistant/backend
mvn -q -DskipTests package     # compiles + packages
mvn -q test                    # runs Phase 1 smoke test
```

Expected: `BUILD SUCCESS`, one test passing (`HealthControllerTest`).

---

## 5. What is NOT verified yet

| Item | Status |
|------|--------|
| Backend compiles & packages | ✅ Verified in this environment |
| Health endpoint unit test | ✅ Verified (MockMvc, no DB) |
| Oracle schema execution | ⚠️ Requires your Oracle 19c instance |
| Hibernate `ddl-auto: validate` against Oracle | ⚠️ Requires Oracle + Phase 2 entities |
| Dialogflow connection | ⚠️ Requires Google Cloud credentials (Phase 3C) |
| Frontend | ⏳ Phase 4 |

---

## 6. Demo credentials (local only)

| Role | Email | Password |
|------|-------|----------|
| Admin | `admin@lumi.local` | `Lumi@12345` |
| User | `demo@lumi.local` | `Lumi@12345` |

**Change these before any real use.** To change: generate a new BCrypt hash and update
`USERS.PASSWORD_HASH`, or use the change-password feature once Phase 2 is built.
