# Complete Guide: Running Matrix Estate CRM API Locally

## Overview
This guide will help you run the Spring Boot backend locally without AWS S3, email, or database credentials. We'll disable these features and create a local development environment.

**Project Tech Stack:**
- Java 21
- Spring Boot 4.0.0
- MySQL Database
- JWT Authentication
- AWS S3 (will disable)
- Email Service (will disable)
- Maven Build Tool

---

## PART 1: Prerequisites & Initial Setup

### 1.1 System Requirements
```
✓ Java 21 (or higher)
✓ Maven 3.6+
✓ Git
✓ VS Code with Java extensions
✓ MySQL Server (optional - can use H2 in-memory DB)
```

### 1.2 Install Java (if not installed)
```bash
# On Ubuntu/Debian
sudo apt update
sudo apt install openjdk-21-jdk

# Verify installation
java -version
```

### 1.3 Install Maven (if not installed)
```bash
# On Ubuntu/Debian
sudo apt install maven

# Verify installation
mvn -version
```

### 1.4 VS Code Java Setup
Install these extensions in VS Code:
- **Extension Pack for Java** (Microsoft)
- **Spring Boot Extension Pack** (Microsoft)
- **Lombok Annotations Support for VS Code** (GaelHalley)

---

## PART 2: Identify External Dependencies

### 2.1 Current External Integrations

| Service | Location | Purpose |
|---------|----------|---------|
| **AWS S3** | `src/main/java/util/AwsS3Util.java` | File upload/download |
| **Email (SMTP)** | `src/main/java/business/impl/EmailService.java` | Send OTP, welcome emails |
| **MySQL Database** | `application.yaml` | Data persistence |
| **Jasypt Encryption** | `src/main/resources/application.yaml` | AWS credential encryption |

### 2.2 Key Configuration Files
- **Main Config:** `src/main/resources/application.yaml` (contains all credentials)
- **AWS Config:** `src/main/java/config/AwsConfig.java` (S3 client initialization)
- **Email Config:** Uses Spring Mail (in `application.yaml`)
- **Database Config:** JDBC MySQL connection string in `application.yaml`

---

## PART 3: Database Setup (Local MySQL)

### 3.1 Install MySQL Server
```bash
# On Ubuntu/Debian
sudo apt install mysql-server

# Start MySQL service
sudo systemctl start mysql
sudo systemctl enable mysql

# Verify installation
mysql --version
```

### 3.2 Create Local Database
```bash
# Connect to MySQL
sudo mysql -u root

# Run these SQL commands:
```sql
CREATE DATABASE matrixestate_db;
CREATE USER 'matrixestate_user'@'localhost' IDENTIFIED BY 'dev@123456';
GRANT ALL PRIVILEGES ON matrixestate_db.* TO 'matrixestate_user'@'localhost';
FLUSH PRIVILEGES;
EXIT;
```

### 3.3 Verify Connection
```bash
mysql -u matrixestate_user -p -h localhost -D matrixestate_db
# Password: dev@123456
```

---

## PART 4: Configure Application for Local Development

### 4.1 Create Local Configuration File

Create/modify `src/main/resources/application-local.yaml`:

```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/matrixestate_db?allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC
    username: matrixestate_user
    password: dev@123456
    driver-class-name: com.mysql.cj.jdbc.Driver
  
  jpa:
    hibernate:
      ddl-auto: update  # Auto-creates tables on startup
    show-sql: false
    properties:
      hibernate:
        format_sql: true
    database-platform: org.hibernate.dialect.MySQLDialect
  
  servlet:
    multipart:
      max-file-size: 20MB
      max-request-size: 20MB
  
  # DISABLE EMAIL - Comment out or remove mail config
  # mail:
  #   host: smtp.gmail.com
  #   port: 587
  #   username: dummy@gmail.com
  #   password: dummy
  
  # Disable async to avoid mail sender initialization
  task:
    execution:
      pool:
        core-size: 0

app:
  jwt:
    secret: N0ZzN2p4OThYdHhRZ2pUcFJtNTdEbEh3VUVFTWtUZ1J1NElxTmxXbA==
    expiration-ms: 86400000
  cors:
    allowed-origins: http://localhost:3000,http://localhost:8080
    allowed-methods: GET,POST,PUT,DELETE,OPTIONS

# DISABLE AWS S3
aws:
  s3:
    access-key: dummy-access-key
    secret-key: dummy-secret-key
    bucket: dummy-bucket

logging:
  level:
    root: INFO
    org.springframework.security: WARN
    org.hibernate.SQL: WARN
    com.latticematrix: DEBUG
```

### 4.2 Update main `application.yaml` (Optional)

If you want to keep the default profile working, update the existing file with the local config values.

---

## PART 5: Disable Email Service

### 5.1 Problem: Email Service Bean Initialization Fails
When Spring Boot starts, it tries to initialize `JavaMailSender` which requires valid SMTP credentials.

### 5.2 Solution: Make Email Service Optional

Create/modify `src/main/java/com/latticematrix/matrixestate/config/MailConfig.java`:

```java
package com.latticematrix.matrixestate.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

@Configuration
public class MailConfig {

    @Bean
    @ConditionalOnProperty(name = "spring.mail.enabled", havingValue = "true", matchIfMissing = false)
    public JavaMailSender javaMailSender() {
        // Only initialize if spring.mail.enabled=true
        return new JavaMailSenderImpl();
    }
}
```

### 5.3 Create Dummy Email Service

Create `src/main/java/com/latticematrix/matrixestate/business/impl/DummyEmailService.java`:

```java
package com.latticematrix.matrixestate.business.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@ConditionalOnProperty(name = "spring.mail.enabled", havingValue = "false", matchIfMissing = true)
public class DummyEmailService {

    public void sendOtpEmail(String toEmail, String otp) {
        log.info("DUMMY EMAIL SERVICE: Would send OTP '{}' to {}", otp, toEmail);
    }

    public void sendUserWelcomeEmailWithResetLink(String toEmail, String username, String resetLink) {
        log.info("DUMMY EMAIL SERVICE: Would send welcome email with reset link to {}", toEmail);
    }

    public void sendWelcomeEmailWithCredentials(String toEmail, String name, String username, String password) {
        log.info("DUMMY EMAIL SERVICE: Would send credentials to {}", toEmail);
    }

    public void sendPasswordChangedEmail(String toEmail, String username) {
        log.info("DUMMY EMAIL SERVICE: Would send password change notification to {}", toEmail);
    }

    public void sendCompanyRegistrationEmail(String toEmail, String companyName) {
        log.info("DUMMY EMAIL SERVICE: Would send company registration email to {}", toEmail);
    }
}
```

### 5.4 Update Original EmailService to Be Optional

Modify `src/main/java/com/latticematrix/matrixestate/business/impl/EmailService.java`:

Add this annotation to the class:
```java
@ConditionalOnProperty(name = "spring.mail.enabled", havingValue = "true", matchIfMissing = false)
```

So the complete EmailService class header becomes:
```java
@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "spring.mail.enabled", havingValue = "true", matchIfMissing = false)
public class EmailService {
    // ... rest of the code
}
```

---

## PART 6: Disable AWS S3

### 6.1 Problem: AWS Config Fails Without Valid Credentials
The `AwsConfig.java` class tries to authenticate with S3 on startup.

### 6.2 Create Dummy AWS S3 Util

Create `src/main/java/com/latticematrix/matrixestate/util/DummyAwsS3Util.java`:

```java
package com.latticematrix.matrixestate.util;

import com.latticematrix.matrixestate.model.PresignedUpload;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
@Slf4j
@ConditionalOnProperty(name = "aws.s3.enabled", havingValue = "false", matchIfMissing = true)
public class DummyAwsS3Util {

    public String s3MultipartUploadFile(MultipartFile file, String bucket, String key) {
        log.info("DUMMY S3: Would upload file '{}' to bucket '{}'", key, bucket);
        return "Uploaded Successfully (DUMMY): " + key;
    }

    public PresignedUpload generatePresignedUrl(String fileType, String bucketName, String key) {
        log.info("DUMMY S3: Would generate presigned upload URL for '{}'", key);
        return new PresignedUpload(key, "http://localhost:8080/dummy-presigned-url/" + key);
    }

    public String generateDownloadPresignedUrl(String bucketName, String key) {
        log.info("DUMMY S3: Would generate presigned download URL for '{}'", key);
        return "http://localhost:8080/dummy-download-url/" + key;
    }

    public void deleteFile(String bucketName, String key) {
        log.info("DUMMY S3: Would delete file '{}' from bucket '{}'", key, bucketName);
    }
}
```

### 6.3 Update Original AwsS3Util

Modify `src/main/java/com/latticematrix/matrixestate/util/AwsS3Util.java`:

Add this annotation to the class:
```java
@ConditionalOnProperty(name = "aws.s3.enabled", havingValue = "true", matchIfMissing = false)
```

### 6.4 Disable AWS Config Bean

Modify `src/main/java/com/latticematrix/matrixestate/config/AwsConfig.java`:

Add `@ConditionalOnProperty` to the entire class:
```java
@Configuration
@ConditionalOnProperty(name = "aws.s3.enabled", havingValue = "true", matchIfMissing = false)
public class AwsConfig {
    // ... rest of config
}
```

### 6.5 Update application-local.yaml

```yaml
aws:
  s3:
    enabled: false  # Disable S3
    access-key: dummy-access-key
    secret-key: dummy-secret-key
    bucket: dummy-bucket
```

---

## PART 7: Handle Password Encryption (Jasypt)

### 7.1 Problem: Jasypt Tries to Decrypt AWS Keys
Even with dummy values, encrypted properties fail.

### 7.2 Solution: Disable Jasypt for Local Development

Update `application-local.yaml`:

```yaml
# Disable Jasypt encryption for local development
jasypt:
  encryptor:
    enabled: false
```

Alternatively, use unencrypted values in application-local.yaml (as shown in Part 4).

---

## PART 8: Step-by-Step Local Run Instructions

### 8.1 Navigate to Project Directory
```bash
cd /path/to/matrix-estate-crm-api
```

### 8.2 Clean and Build Project
```bash
# Clean previous builds
mvn clean

# Download dependencies and compile
mvn compile

# Package the application
mvn package -DskipTests
```

**What This Does:**
- Downloads all Maven dependencies
- Compiles Java source code
- Runs tests (skipped with -DskipTests)
- Creates a JAR file in the `target/` directory

### 8.3 Run the Application

**Option A: Using Maven**
```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=local"
```

**Option B: Using Java (after packaging)**
```bash
java -jar target/matrixestate-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
```

**Option C: From VS Code**
1. Open the project in VS Code
2. Press `Ctrl+Shift+D` to open Debug view
3. Click "Run and Debug"
4. Select the run configuration (Spring Boot)
5. Or press `F5` if pre-configured

### 8.4 Verify Application Started
Look for these log messages:

```
2024-XX-XX XX:XX:XX.XXX  INFO  MatrixestateApplication : Started MatrixestateApplication in XX.XXX seconds
2024-XX-XX XX:XX:XX.XXX  INFO  DispatcherServlet : Initializing Spring DispatcherServlet 'dispatcherServlet'
```

The application should be available at: **http://localhost:8080**

---

## PART 9: Test the Application

### 9.1 Health Check Endpoint
```bash
curl http://localhost:8080/actuator/health 2>/dev/null | json_pp
```

### 9.2 API Testing

**Create a Test User (Sign Up)**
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

**Login**
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "password": "Test@1234"
  }'
```

You'll receive a response with a JWT token:
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "username": "testuser"
}
```

---

## PART 10: Common Errors & Solutions

### Error 1: "Failed to configure a DataSource"
**Cause:** MySQL not running or wrong connection string

**Solution:**
```bash
# Check if MySQL is running
sudo systemctl status mysql

# If not running, start it
sudo systemctl start mysql

# Verify connection
mysql -u matrixestate_user -p -h localhost
# Password: dev@123456
```

### Error 2: "Class not found: com.mysql.cj.jdbc.Driver"
**Cause:** MySQL connector JAR not downloaded

**Solution:**
```bash
# Clean Maven cache and re-download
rm -rf ~/.m2/repository/com/mysql
mvn clean install
```

### Error 3: "Bean creation failed for AwsConfig/EmailService"
**Cause:** These components trying to initialize with invalid credentials

**Solution:**
```bash
# Use the local profile with dummies disabled
mvn spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=local"
```

### Error 4: "Port 8080 already in use"
**Cause:** Another application using the port

**Solution:**
```bash
# Find process using port 8080
lsof -i :8080

# Kill the process
kill -9 <PID>

# Or change the port in application-local.yaml:
# server:
#   port: 8081
```

### Error 5: "Cannot load property key 'xxx' for encryption"
**Cause:** Jasypt encryption enabled but no encryption key provided

**Solution:** Disable Jasypt for local development (already covered in Part 7)

---

## PART 11: IDE Configuration (VS Code)

### 11.1 Launch Configuration for Debugging

Create `.vscode/launch.json`:

```json
{
  "version": "0.2.0",
  "configurations": [
    {
      "type": "java",
      "name": "Spring Boot App (Local)",
      "request": "launch",
      "cwd": "${workspaceFolder}",
      "mainClass": "com.latticematrix.matrixestate.MatrixestateApplication",
      "projectName": "matrixestate",
      "args": "--spring.profiles.active=local",
      "console": "internalConsole",
      "internalConsoleOptions": "neverOpen"
    }
  ]
}
```

### 11.2 Save and Debug
1. Save the file
2. Press `F5` or `Ctrl+Shift+D` → Run
3. Application will start with debugger attached
4. You can set breakpoints with `F9`

### 11.3 Maven in VS Code

Create `.vscode/settings.json`:

```json
{
  "maven.executable.path": "/usr/bin/mvn",
  "maven.terminal.useJavaHome": true,
  "java.home": "/usr/lib/jvm/java-21-openjdk-amd64"
}
```

---

## PART 12: Project Structure Reference

```
matrix-estate-crm-api/
├── src/
│   ├── main/
│   │   ├── java/com/latticematrix/matrixestate/
│   │   │   ├── MatrixestateApplication.java          (Main class)
│   │   │   ├── business/                             (Business logic)
│   │   │   │   ├── impl/
│   │   │   │   │   ├── EmailService.java            (Email service - DISABLE)
│   │   │   │   │   └── DummyEmailService.java       (Dummy replacement)
│   │   │   │   └── *Business.java                   (Interfaces)
│   │   │   ├── config/                              (Configurations)
│   │   │   │   ├── AwsConfig.java                   (AWS S3 config - DISABLE)
│   │   │   │   ├── MailConfig.java                  (Email config)
│   │   │   │   └── SecurityConfig.java              (Spring Security)
│   │   │   ├── controller/                          (REST endpoints)
│   │   │   ├── entity/                              (JPA entities)
│   │   │   ├── model/                               (DTOs)
│   │   │   ├── repository/                          (Database access)
│   │   │   ├── util/
│   │   │   │   ├── AwsS3Util.java                   (S3 utility - DISABLE)
│   │   │   │   └── DummyAwsS3Util.java              (Dummy replacement)
│   │   │   └── exception/                           (Error handling)
│   │   └── resources/
│   │       ├── application.yaml                      (Main config)
│   │       └── application-local.yaml                (Local development config)
│   └── test/                                         (Unit tests)
├── pom.xml                                           (Maven dependencies)
├── mvnw & mvnw.cmd                                  (Maven wrappers)
└── target/                                           (Build output)
```

---

## PART 13: Minimal Working Configuration File

**`application-local.yaml` - Complete Copy & Paste Ready:**

```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/matrixestate_db?allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC
    username: matrixestate_user
    password: dev@123456
    driver-class-name: com.mysql.cj.jdbc.Driver
  
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false
    properties:
      hibernate:
        format_sql: true
    database-platform: org.hibernate.dialect.MySQLDialect
  
  servlet:
    multipart:
      max-file-size: 20MB
      max-request-size: 20MB
  
  task:
    execution:
      pool:
        core-size: 0

app:
  jwt:
    secret: N0ZzN2p4OThYdHhRZ2pUcFJtNTdEbEh3VUVFTWtUZ1J1NElxTmxXbA==
    expiration-ms: 86400000
  cors:
    allowed-origins: http://localhost:3000,http://localhost:8080
    allowed-methods: GET,POST,PUT,DELETE,OPTIONS

aws:
  s3:
    enabled: false
    access-key: dummy
    secret-key: dummy
    bucket: dummy

jasypt:
  encryptor:
    enabled: false

logging:
  level:
    root: INFO
    org.springframework.security: WARN
    org.hibernate.SQL: WARN
    com.latticematrix: DEBUG
    org.springframework.web: DEBUG
```

---

## PART 14: Quick Start Checklist

- [ ] Java 21 installed (`java -version`)
- [ ] Maven installed (`mvn -version`)
- [ ] MySQL running (`sudo systemctl status mysql`)
- [ ] Database created and user set up
- [ ] `application-local.yaml` created in `src/main/resources/`
- [ ] Email service disabled (dummy service created)
- [ ] AWS S3 disabled (dummy service created)
- [ ] Project cleaned (`mvn clean`)
- [ ] Dependencies downloaded (`mvn install`)
- [ ] Run with: `mvn spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=local"`
- [ ] Test at: http://localhost:8080

---

## PART 15: Additional Resources

### Useful Commands
```bash
# View all active beans
curl http://localhost:8080/actuator/beans | jq '.'

# View application properties
curl http://localhost:8080/actuator/configprops | jq '.'

# View environment variables
curl http://localhost:8080/actuator/env | jq '.'

# View logs
tail -f target/*.log

# Stop the application
# Press Ctrl+C in the terminal
```

### Documentation Links
- Spring Boot Docs: https://spring.io/projects/spring-boot
- JPA/Hibernate: https://hibernate.org/orm/documentation/
- Spring Security: https://spring.io/projects/spring-security
- JWT with Java: https://jwt.io/

### Troubleshooting Logs Location
```bash
# Spring Boot logs (usually printed to console)
# If logs are redirected to file:
cat target/spring.log

# System logs
journalctl -u mysql -n 50

# Check database logs
sudo tail -f /var/log/mysql/error.log
```

---

## Summary

You now have everything to run the Matrix Estate CRM API locally! 

**The main changes you made:**
1. ✅ Created `application-local.yaml` with local MySQL credentials
2. ✅ Disabled AWS S3 with dummy services
3. ✅ Disabled email service with dummy services
4. ✅ Set up local MySQL database
5. ✅ Configured Spring profiles to use local configuration

**To run the project:**
```bash
cd matrix-estate-crm-api
mvn clean install
mvn spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=local"
```

The application will start on **http://localhost:8080** without needing AWS or email credentials!

