# 🚀 Matrix Estate CRM API - Local Development Setup

## ⚡ QUICK START (5 minutes)

### Step 1: Create Local Database
```bash
sudo mysql -u root
```

Then copy-paste these SQL commands:
```sql
CREATE DATABASE matrixestate_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'matrixestate_user'@'localhost' IDENTIFIED BY 'dev@123456';
GRANT ALL PRIVILEGES ON matrixestate_db.* TO 'matrixestate_user'@'localhost';
FLUSH PRIVILEGES;
EXIT;
```

### Step 2: Build Project
```bash
cd matrix-estate-crm-api
mvn clean install
```

### Step 3: Run with Local Profile
```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=local"
```

✅ **App ready at: http://localhost:8080**

---

## 📚 Full Documentation

This project now includes comprehensive setup guides:

| Document | Purpose |
|----------|---------|
| `DOCS/START_HERE.txt` | **👈 Start here** - Quick visual guide |
| `DOCS/LOCAL_SETUP_GUIDE.md` | Complete 15-part reference guide |
| `DOCS/QUICK_REFERENCE.md` | Quick commands & troubleshooting |
| `DOCS/SETUP_README.md` | Overview of all files |

---

## ✨ What's Changed (NEW FILES ADDED)

### 1. **Configuration**
```
✅ src/main/resources/application-local.yaml
   - Local MySQL configuration
   - AWS S3 disabled
   - Email service disabled
   - All settings for local development
```

### 2. **Dummy Services** (for testing without credentials)
```
✅ src/main/java/.../business/impl/DummyEmailService.java
   - Logs emails instead of sending them

✅ src/main/java/.../util/DummyAwsS3Util.java
   - Logs S3 operations instead of uploading
```

### 3. **Updated Original Files**
```
✅ Modified: src/main/java/.../business/impl/EmailService.java
   - Added @ConditionalOnProperty annotation
   - Only loads when spring.mail.enabled=true

✅ Modified: src/main/java/.../util/AwsS3Util.java
   - Added @ConditionalOnProperty annotation
   - Only loads when aws.s3.enabled=true

✅ Modified: src/main/java/.../config/AwsConfig.java
   - Added @ConditionalOnProperty annotation
   - Only loads when aws.s3.enabled=true
```

### 4. **Documentation** (in DOCS/ folder)
```
✅ Complete setup guides
✅ Quick reference
✅ Troubleshooting
✅ API testing examples
```

---

## 🔍 Project Structure

```
matrix-estate-crm-api/
├── DOCS/                              ← NEW: All documentation
│   ├── START_HERE.txt
│   ├── LOCAL_SETUP_GUIDE.md
│   ├── QUICK_REFERENCE.md
│   ├── SETUP_README.md
│   └── FILE_MANIFEST.txt
│
├── LOCAL_SETUP.md                    ← NEW: This file
│
├── src/main/resources/
│   ├── application.yaml              (original - production config)
│   └── application-local.yaml        ← NEW: Local development config
│
├── src/main/java/com/latticematrix/matrixestate/
│   ├── business/impl/
│   │   ├── EmailService.java         (modified - added conditional)
│   │   └── DummyEmailService.java    ← NEW: For local testing
│   │
│   ├── util/
│   │   ├── AwsS3Util.java            (modified - added conditional)
│   │   └── DummyAwsS3Util.java       ← NEW: For local testing
│   │
│   ├── config/
│   │   ├── AwsConfig.java            (modified - added conditional)
│   │   └── ... other configs
│   │
│   └── ... other source files
│
└── pom.xml                           (unchanged)
```

---

## 🎯 How It Works

### What Happens on Startup

1. **Spring loads `application-local.yaml`** (because of `--spring.profiles.active=local`)

2. **Conditional Bean Loading:**
   - `aws.s3.enabled=false` → AwsConfig NOT loaded → DummyAwsS3Util used
   - `spring.mail.enabled=false` → EmailService NOT loaded → DummyEmailService used

3. **Dummy Services:**
   - Log all operations to console
   - Return dummy data/URLs
   - No external credentials needed
   - Perfect for testing locally

4. **MySQL Connection:**
   - Connects to local matrixestate_db
   - Creates tables automatically (JPA ddl-auto: update)
   - Full database functionality available

---

## 🧪 Test It Works

### Health Check
```bash
curl http://localhost:8080/actuator/health
```

### Register User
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

You'll get a response with JWT token:
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "username": "testuser"
}
```

---

## ✅ Prerequisites Check

```bash
# Java 21+
java -version

# Maven 3.6+
mvn -version

# MySQL running
sudo systemctl status mysql
```

---

## 🔧 Troubleshooting

### Port 8080 Already in Use
```bash
lsof -i :8080
kill -9 <PID>
# Or change port in application-local.yaml
```

### MySQL Connection Fails
```bash
# Start MySQL
sudo systemctl start mysql

# Verify database exists
mysql -u matrixestate_user -p matrixestate_db
# Password: dev@123456
```

### Bean Creation Failed
```bash
# Make sure you're using --spring.profiles.active=local
mvn spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=local"
```

### Maven Dependencies Issue
```bash
# Clean and reinstall
mvn clean install
```

---

## 📖 Read the Documentation!

For complete details, read these in order:

1. **START_HERE.txt** (5 min) - Overview with 3-step quick start
2. **QUICK_REFERENCE.md** (10 min) - Commands and quick fixes
3. **LOCAL_SETUP_GUIDE.md** (30 min) - Complete reference with 15 parts

All files are in the `DOCS/` folder!

---

## 🎓 What You Can Do Now

✅ Run the entire application locally
✅ Test all REST API endpoints
✅ Use JWT authentication
✅ Test database operations
✅ Mock S3 file uploads
✅ Mock email sending
✅ Debug with breakpoints
✅ Modify and test code
✅ Integrate with frontend

---

## 🚀 Next Steps

1. **Read the documentation** (DOCS/ folder)
2. **Test the API endpoints** (see DOCS/QUICK_REFERENCE.md)
3. **Create sample data** through the API
4. **Connect your frontend** (React/Angular)
5. **Add new features** and test them locally

---

## 💡 Key Features

✅ **No AWS credentials needed** - Dummy S3 service logs operations
✅ **No SMTP configuration needed** - Dummy email service logs emails
✅ **No external dependencies** - Fully local MySQL database
✅ **All features work** - Complete REST API functional
✅ **Database auto-migration** - Tables created automatically
✅ **JWT authentication** - Fully functional locally
✅ **Debug-ready** - Enhanced logging for development
✅ **Production-safe** - Can switch back to production config easily

---

## 📋 Configuration File Locations

**For local development (USE THIS):**
```
src/main/resources/application-local.yaml
```

**For production (original):**
```
src/main/resources/application.yaml
```

**To switch profiles:**
```bash
# Local (default for this setup)
--spring.profiles.active=local

# Production (your original config)
--spring.profiles.active=default
```

---

## 🎉 You're All Set!

Everything is configured and ready to go:

✅ Configuration files ready
✅ Dummy services integrated
✅ Documentation complete
✅ All code changes applied
✅ No external credentials needed

**Start with:** `DOCS/START_HERE.txt`

**Run with:** `mvn spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=local"`

**Visit:** `http://localhost:8080`

Happy coding! 🚀

---

## 📞 Quick Reference

| Command | Purpose |
|---------|---------|
| `mvn clean install` | Build project |
| `mvn spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=local"` | Run locally |
| `curl http://localhost:8080/actuator/health` | Health check |
| `sudo systemctl status mysql` | Check MySQL |
| `lsof -i :8080` | Check port 8080 |

See `DOCS/QUICK_REFERENCE.md` for more commands!
