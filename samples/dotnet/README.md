# SecureShop .NET Sample - Workshop Guide

## ⚠️ WARNING: INTENTIONALLY VULNERABLE CODE
This application contains **intentional security vulnerabilities** for educational purposes.
**DO NOT deploy to production or use as a reference for secure coding!**

## Quick Start

### Prerequisites
- .NET 8 SDK
- Visual Studio 2022 or VS Code with C# extension

### Running the Application

```bash
# Navigate to the solution directory
cd samples/dotnet

# Restore packages
dotnet restore

# Run the application
dotnet run --project SecureShop.Api
```

The API will start at: **http://localhost:5000**

### Swagger UI
Open http://localhost:5000/swagger to explore the API endpoints.

---

## Workshop Exercises

### Exercise 1: Use the Code Review Agent

1. Open `Controllers/UserController.cs` in VS Code
2. Open GitHub Copilot Chat
3. Select `@code-review` agent
4. Type: `Review this controller for code quality issues`

**Expected findings:**
- Magic numbers without constants
- Methods doing too many things
- Missing input validation
- Poor error handling practices

### Exercise 2: Use the Security Review Agent

1. Keep `Controllers/UserController.cs` open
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
@security-review Analyze Controllers/FileController.cs

@code-review Review Controllers/OrderController.cs
```

---

## Vulnerability Catalog

### UserController.cs
| Vulnerability | OWASP | Location |
|--------------|-------|----------|
| SQL Injection | A03 | GetUser(), SearchUsers(), Login() |
| Hardcoded Secrets | A02 | Class fields |
| Weak Cryptography | A02 | HashPasswordMD5() |
| Broken Access Control | A01 | DeleteUser(), UpdateProfile() |
| Security Misconfiguration | A05 | Error responses with stack traces |

### FileController.cs
| Vulnerability | OWASP | Location |
|--------------|-------|----------|
| Path Traversal | A01 | DownloadFile(), GetLogs() |
| SSRF | A10 | FetchUrl() |
| Command Injection | A03 | PingHost() |
| Insecure Deserialization | A08 | ProcessData() |

### OrderController.cs
| Vulnerability | OWASP | Location |
|--------------|-------|----------|
| IDOR | A01 | GetCustomerOrders() |
| Missing Authorization | A01 | All methods |
| Business Logic Flaws | A04 | CancelOrder() |

### ProductController.cs
| Vulnerability | OWASP | Location |
|--------------|-------|----------|
| Race Condition | A04 | UpdateInventory() |
| Business Logic | A04 | CalculateDiscount() |
| Information Disclosure | A05 | GetProduct() errors |

---

## Testing Vulnerabilities (For Learning)

### SQL Injection Test
```bash
# Get user with SQL injection
curl "http://localhost:5000/api/user/1'%20OR%20'1'='1"
```

### Path Traversal Test
```bash
# Attempt to read system files
curl "http://localhost:5000/api/file/download?filename=..\..\..\..\windows\win.ini"
```

### IDOR Test
```bash
# Access another user's orders
curl "http://localhost:5000/api/order/customer/999"
```

---

## Code Quality Issues Summary

1. **Magic Numbers**: Discount percentages, timeouts hardcoded
2. **Large Methods**: ProcessOrder() does validation, calculation, persistence, email
3. **Missing Validation**: No null checks, no input sanitization
4. **Poor Error Handling**: Empty catch blocks, swallowed exceptions
5. **No Logging Standards**: Inconsistent, sensitive data in logs
6. **Global Mutable State**: Static dictionaries for caching

---

## Next Steps

After reviewing with the agents:

1. **Create fixes** for the vulnerabilities found
2. **Run agents again** to verify fixes
3. **Document patterns** you want to prevent
4. **Customize agents** with your team's standards
