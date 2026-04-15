# SecureShop Java Sample - Workshop Guide

## ⚠️ WARNING: INTENTIONALLY VULNERABLE CODE
This application contains **intentional security vulnerabilities** for educational purposes.
**DO NOT deploy to production or use as a reference for secure coding!**

## Quick Start

### Prerequisites
- Java 17 or higher
- Maven 3.6+

### Running the Application

```bash
# Navigate to the Java project directory
cd samples/java

# Build and run with Maven
mvn spring-boot:run

# Or build and run JAR
mvn clean package
java -jar target/secureshop-api-1.0.0.jar
```

The API will start at: **http://localhost:8080**

### Available URLs
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **API Docs**: http://localhost:8080/api-docs
- **H2 Console**: http://localhost:8080/h2-console
  - JDBC URL: `jdbc:h2:mem:secureshopdb`
  - Username: `sa`
  - Password: `password`

---

## Workshop Exercises

### Exercise 1: Use the Code Review Agent

1. Open `controller/UserController.java` in VS Code
2. Open GitHub Copilot Chat
3. Select `@code-review` agent
4. Type: `Review this controller for code quality issues`

**Expected findings:**
- Magic numbers without constants
- Methods doing too many things
- Missing input validation
- Poor exception handling

### Exercise 2: Use the Security Review Agent

1. Keep `controller/UserController.java` open
2. Select `@security-review` agent  
3. Type: `Scan this file for security vulnerabilities`

**Expected findings:**
- SQL Injection (CWE-89)
- Hardcoded credentials (CWE-798)
- Weak password hashing - MD5 (CWE-328)
- Information disclosure in errors (CWE-209)
- Missing authorization (CWE-862)

### Exercise 3: Review Multiple Files

Try the agents on different controllers:

```
@security-review Analyze controller/FileController.java

@code-review Review controller/OrderController.java
```

---

## Vulnerability Catalog

### UserController.java
| Vulnerability | OWASP | Location |
|--------------|-------|----------|
| SQL Injection | A03 | getUser(), searchUsers(), login() |
| Hardcoded Secrets | A02 | Class constants |
| Weak Cryptography | A02 | hashPasswordMD5() |
| Broken Access Control | A01 | deleteUser(), updateProfile() |
| User Enumeration | A07 | login() |
| Security Misconfiguration | A05 | Error responses with stack traces |

### FileController.java
| Vulnerability | OWASP | Location |
|--------------|-------|----------|
| Path Traversal | A01 | downloadFile(), getLogs() |
| SSRF | A10 | fetchUrl() |
| Command Injection | A03 | pingHost(), executeCommand() |
| XXE | A05 | parseXml() |
| Insecure Deserialization | A08 | deserializeData() |

### OrderController.java
| Vulnerability | OWASP | Location |
|--------------|-------|----------|
| IDOR | A01 | getCustomerOrders(), getOrder() |
| Missing Authorization | A01 | All methods |
| Business Logic Flaws | A04 | cancelOrder(), updateOrderStatus() |
| Logging Sensitive Data | A09 | processOrder() |

### ProductController.java
| Vulnerability | OWASP | Location |
|--------------|-------|----------|
| Race Condition | A04 | updateInventory() |
| Business Logic | A04 | calculateDiscount() |
| Information Disclosure | A05 | getProduct() errors |
| No Pagination | A04 | getProducts() |

---

## Project Structure

```
src/main/java/com/secureshop/
├── SecureShopApplication.java    # Main application
├── config/
│   └── DataInitializer.java      # Database seeding
├── controller/
│   ├── UserController.java       # Auth & user management
│   ├── OrderController.java      # Order processing
│   ├── FileController.java       # File operations
│   └── ProductController.java    # Product catalog
├── dto/
│   ├── LoginRequest.java
│   ├── RegisterRequest.java
│   ├── UpdateProfileRequest.java
│   └── OrderRequest.java
├── model/
│   ├── User.java
│   ├── Product.java
│   └── Order.java
└── repository/
    ├── UserRepository.java
    ├── ProductRepository.java
    └── OrderRepository.java
```

---

## Testing Vulnerabilities (For Learning)

### SQL Injection Test
```bash
# Get user with SQL injection
curl "http://localhost:8080/api/users/1%20OR%201=1"

# Search with SQL injection
curl "http://localhost:8080/api/users/search?searchTerm=%27%20OR%20%271%27=%271"
```

### Path Traversal Test
```bash
# Attempt to read system files
curl "http://localhost:8080/api/files/download?filename=../../../etc/passwd"
```

### XXE Test
```bash
curl -X POST "http://localhost:8080/api/files/parse-xml" \
  -H "Content-Type: application/xml" \
  -d '<?xml version="1.0"?><!DOCTYPE foo [<!ENTITY xxe SYSTEM "file:///etc/passwd">]><foo>&xxe;</foo>'
```

### IDOR Test
```bash
# Access another user's orders
curl "http://localhost:8080/api/orders/customer/999"
```

---

## Code Quality Issues Summary

1. **Magic Numbers**: Discount percentages, timeouts hardcoded
2. **God Methods**: processOrder() handles validation, calculation, persistence
3. **Missing Validation**: No null checks, no input sanitization
4. **Poor Error Handling**: Swallowed exceptions, generic catch blocks
5. **No Logging Standards**: Sensitive data in logs
6. **Global Mutable State**: Static HashMap for caching
7. **Missing @Transactional**: No transaction management
8. **N+1 Queries**: Individual saves in bulk operations

---

## Next Steps

After reviewing with the agents:

1. **Create fixes** for the vulnerabilities found
2. **Run agents again** to verify fixes
3. **Document patterns** you want to prevent
4. **Customize agents** with your team's Java standards
