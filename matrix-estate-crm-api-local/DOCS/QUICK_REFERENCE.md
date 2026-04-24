# ⚡ Quick Start Reference - Matrix Estate CRM API

## 🎯 5-Minute Quick Start

### Step 1: Set Up MySQL Database
```bash
# Connect to MySQL
sudo mysql -u root

# Run these SQL commands:
```
```sql
CREATE DATABASE matrixestate_db;
CREATE USER 'matrixestate_user'@'localhost' IDENTIFIED BY 'dev@123456';
GRANT ALL PRIVILEGES ON matrixestate_db.* TO 'matrixestate_user'@'localhost';
FLUSH PRIVILEGES;
EXIT;
```

### Step 2: Copy Configuration File
```bash
# Navigate to your project
cd /path/to/matrix-estate-crm-api

# Copy the provided application-local.yaml to the right location
cp application-local.yaml src/main/resources/
```

### Step 3: Add Dummy Services
```bash
# Create dummy email service
mkdir -p src/main/java/com/latticematrix/matrixestate/business/impl
cp DummyEmailService.java src/main/java/com/latticematrix/matrixestate/business/impl/

# Create dummy S3 service
mkdir -p src/main/java/com/latticematrix/matrixestate/util
cp DummyAwsS3Util.java src/main/java/com/latticematrix/matrixestate/util/
```

### Step 4: Build & Run
```bash
# Clean and build
mvn clean install

# Run with local profile
mvn spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=local"
```

✅ **Application will be available at: http://localhost:8080**

---

## 📝 Essential Commands

### Database Setup (Copy & Paste)
```bash
sudo mysql -u root
```

```sql
CREATE DATABASE matrixestate_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'matrixestate_user'@'localhost' IDENTIFIED BY 'dev@123456';
GRANT ALL PRIVILEGES ON matrixestate_db.* TO 'matrixestate_user'@'localhost';
FLUSH PRIVILEGES;
EXIT;
```

### Verify Database Connection
```bash
mysql -u matrixestate_user -p -h localhost matrixestate_db
# Password: dev@123456
# Then type: SHOW TABLES;
```

### Build Project
```bash
cd matrix-estate-crm-api
mvn clean install
```

### Run Application (3 Options)

**Option 1: Maven Spring Boot Plugin**
```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=local"
```

**Option 2: Java JAR**
```bash
java -jar target/matrixestate-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
```

**Option 3: VS Code Debug (F5)**
- Make sure `.vscode/launch.json` is configured
- Press F5 to debug with breakpoints

---

## 🧪 Test API Endpoints

### Health Check
```bash
curl http://localhost:8080/actuator/health
```

### Register New User
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "email": "test@example.com",
    "password": "Test@1234",
    "firstName": "Test",
    "lastName": "User"
  }'
```

### Login & Get JWT Token
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "password": "Test@1234"
  }'
```

Response will include JWT token:
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "username": "testuser"
}
```

### Use Token to Access Protected Endpoint
```bash
curl -X GET http://localhost:8080/api/users/me \
  -H "Authorization: Bearer YOUR_JWT_TOKEN_HERE"
```

---

## 🔧 Configuration Files Needed

### 1. `src/main/resources/application-local.yaml` (✅ Provided)
```yaml
# Copy the provided application-local.yaml file here
# Location: src/main/resources/application-local.yaml
```

### 2. `src/main/java/com/latticematrix/matrixestate/business/impl/DummyEmailService.java` (✅ Provided)
```java
// Copy the provided DummyEmailService.java file here
// This replaces the real EmailService that requires SMTP
```

### 3. `src/main/java/com/latticematrix/matrixestate/util/DummyAwsS3Util.java` (✅ Provided)
```java
// Copy the provided DummyAwsS3Util.java file here
// This replaces the real AwsS3Util that requires AWS credentials
```

---

## ❌ Common Issues & Quick Fixes

### Issue: "Port 8080 already in use"
```bash
# Find process using port 8080
lsof -i :8080

# Kill it
kill -9 <PID>

# Or change port in application-local.yaml:
# server:
#   port: 8081
```

### Issue: "Failed to configure a DataSource: 'url' attribute is not specified"
```bash
# MySQL not running
sudo systemctl start mysql

# Verify it's running
sudo systemctl status mysql
```

### Issue: "Class not found: com.mysql.cj.jdbc.Driver"
```bash
# Maven cache issue - clean and reinstall
rm -rf ~/.m2/repository/com/mysql
mvn clean install
```

### Issue: "Bean creation failed for AwsConfig"
```bash
# Using provided application-local.yaml with aws.s3.enabled: false
# This should already be fixed - verify the config file is copied correctly
```

### Issue: "Cannot load property key for encryption"
```bash
# Jasypt encryption issue
# Solution: Use provided application-local.yaml with jasypt.encryptor.enabled: false
```

---

## 📊 Project Dependencies

Essential dependencies included:
- ✅ Spring Boot 4.0.0
- ✅ Spring Data JPA
- ✅ Spring Security
- ✅ JWT (JJWT)
- ✅ MySQL Connector
- ✅ Lombok
- ✅ AWS SDK v2 (optional - disabled for local)
- ✅ Jasypt (optional - disabled for local)

---

## 🗂️ File Locations (Where to Put Files)

```
matrix-estate-crm-api/
├── src/main/resources/
│   ├── application.yaml              (Original - don't modify much)
│   └── application-local.yaml        ← COPY PROVIDED FILE HERE
│
├── src/main/java/com/latticematrix/matrixestate/
│   ├── business/impl/
│   │   ├── EmailService.java         (Original - leave as is)
│   │   └── DummyEmailService.java    ← COPY PROVIDED FILE HERE
│   │
│   └── util/
│       ├── AwsS3Util.java            (Original - leave as is)
│       └── DummyAwsS3Util.java       ← COPY PROVIDED FILE HERE
│
└── pom.xml                           (Don't modify)
```

---

## 🚀 What Happens When You Run

When you execute:
```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=local"
```

The application will:

1. ✅ Load `application-local.yaml` configuration
2. ✅ Connect to local MySQL database (matrixestate_db)
3. ✅ Create tables automatically (ddl-auto: update)
4. ✅ Load DummyAwsS3Util (logs S3 operations)
5. ✅ Load DummyEmailService (logs emails)
6. ✅ Initialize Spring Security & JWT
7. ✅ Start REST API on port 8080
8. ✅ Log: "Started MatrixestateApplication in X.XXX seconds"

---

## 📱 Testing with Postman/Insomnia

### Import Collection
Create a new collection with these endpoints:

```
POST /api/auth/register
POST /api/auth/login
GET  /api/users/me
POST /api/companies
GET  /api/companies
POST /api/properties
GET  /api/properties
```

### Variables to Use
```
base_url: http://localhost:8080
token: (paste JWT from login response)
```

---

## 🔍 Debugging in VS Code

### Set Breakpoints
- Click on line number → Red dot appears
- Run with F5
- Execution will stop at breakpoint

### Watch Variables
- Right-click variable → Add to Watch
- View in Debug sidebar

### Common Breakpoint Locations
- `AuthController.java` - Line with `@PostMapping("/login")`
- `UserBusinessImpl.java` - Line with business logic
- `UserRepository.java` - Line with database queries

---

## 📚 Documentation Links

- **Spring Boot**: https://spring.io/projects/spring-boot
- **JPA/Hibernate**: https://hibernate.org
- **Spring Security**: https://spring.io/projects/spring-security
- **JWT Tokens**: https://jwt.io
- **MySQL**: https://dev.mysql.com

---

## ✨ Key Features of Setup

✅ No AWS credentials needed
✅ No SMTP/email credentials needed
✅ No external API calls required
✅ Fully local MySQL database
✅ JWT authentication works
✅ All business logic intact
✅ Complete REST API functional
✅ Database auto-migrations enabled
✅ Detailed logging for debugging
✅ Ready for frontend integration

---

## 📋 Checklist Before Running

- [ ] Java 21 installed
- [ ] Maven installed
- [ ] MySQL running (`sudo systemctl status mysql`)
- [ ] Database created with correct name
- [ ] Database user created with correct credentials
- [ ] `application-local.yaml` copied to `src/main/resources/`
- [ ] `DummyEmailService.java` copied to business/impl/
- [ ] `DummyAwsS3Util.java` copied to util/
- [ ] No other application using port 8080
- [ ] VS Code Java extensions installed (optional)

---

## 🎓 Beginner Tips

1. **Always use `--spring.profiles.active=local`** when running
2. **Check logs carefully** - they tell you what's wrong
3. **Test database connection** - run `SHOW TABLES;` in MySQL
4. **Use Postman** - easier than curl for API testing
5. **Check ports** - default is 8080, change if occupied
6. **Keep files organized** - don't delete or move files randomly
7. **Use git** - commit working state before making changes
8. **Read error messages** - they're usually helpful
9. **Check Spring Boot logs** - look for "Started" message
10. **Enable DEBUG logging** - helpful for troubleshooting

---

## 🆘 Still Having Issues?

Check these in order:

1. **MySQL Status**: `sudo systemctl status mysql` - Should be "running"
2. **Database Exists**: `mysql -u matrixestate_user -p matrixestate_db` - Should connect
3. **Maven Cache**: `mvn clean install` - Fresh build
4. **Port Conflict**: `lsof -i :8080` - Check if something else using port
5. **Java Version**: `java -version` - Should be 21+
6. **Configuration**: Verify `application-local.yaml` in correct location
7. **Dummy Services**: Verify both `.java` files are in correct packages
8. **Logs**: Read full console output - error might be at the end

---

## 🎯 Next Steps

After successful startup:

1. Test API endpoints (see Testing section above)
2. Create sample data through API
3. View database with MySQL Workbench or CLI
4. Integrate with frontend (React/Angular)
5. Add more features as needed
6. Use for learning Spring Boot

Happy coding! 🚀

