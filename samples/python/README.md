# SecureShop Python API

⚠️ **INTENTIONALLY VULNERABLE APPLICATION FOR WORKSHOP USE ONLY** ⚠️

This Flask application contains **intentional security vulnerabilities** for educational purposes in the GitHub Copilot Custom Agents Workshop. **DO NOT deploy to production!**

## Quick Start

### Prerequisites
- Python 3.10 or higher
- pip (Python package manager)

### Installation

```bash
# Navigate to the python samples directory
cd samples/python

# Create virtual environment (recommended)
python -m venv venv

# Activate virtual environment
# On Windows:
venv\Scripts\activate
# On macOS/Linux:
source venv/bin/activate

# Install dependencies
pip install -r requirements.txt
```

### Running the Application

```bash
# Run the Flask application
python app.py
```

The API will start on **http://localhost:5001**

### Access Points
- **API Root**: http://localhost:5001/
- **Swagger UI**: http://localhost:5001/swagger/
- **Health Check**: http://localhost:5001/health

## Project Structure

```
samples/python/
├── app.py              # Main Flask application with vulnerable endpoints
├── models.py           # SQLAlchemy models (User, Product, Order)
├── requirements.txt    # Python dependencies
├── .env               # Environment configuration (with hardcoded secrets!)
└── README.md          # This file
```

## Vulnerability Matrix

### 🔐 User Endpoints (`/api/users/`)

| Vulnerability | Endpoint | CWE |
|---------------|----------|-----|
| SQL Injection | `/api/users/login` | CWE-89 |
| SQL Injection | `/api/users/search` | CWE-89 |
| User Enumeration | `/api/users/login` | CWE-204 |
| Weak Password Hashing (MD5) | `/api/users/hash-password` | CWE-328 |
| Missing Authentication | `/api/users/<id>` | CWE-306 |
| IDOR | `/api/users/<id>` | CWE-639 |
| Information Exposure | All user endpoints | CWE-200 |

### 📁 File Endpoints (`/api/files/`)

| Vulnerability | Endpoint | CWE |
|---------------|----------|-----|
| Path Traversal | `/api/files/download` | CWE-22 |
| Command Injection | `/api/files/process` | CWE-78 |
| OS Command Injection | `/api/files/exec` | CWE-78 |
| Code Injection (eval) | `/api/files/exec` | CWE-94 |
| SSRF | `/api/files/fetch-url` | CWE-918 |
| XXE | `/api/files/parse-xml` | CWE-611 |

### 📦 Order Endpoints (`/api/orders/`)

| Vulnerability | Endpoint | CWE |
|---------------|----------|-----|
| IDOR | `/api/orders/<id>` | CWE-639 |
| Mass Assignment | `/api/orders` (POST/PUT) | CWE-915 |
| Missing Authorization | All order endpoints | CWE-862 |
| Price Manipulation | `/api/orders` (POST) | CWE-20 |
| Hardcoded Discount Codes | `/api/orders/apply-discount` | CWE-798 |
| Race Condition | Stock operations | CWE-362 |

### 🛠️ Admin Endpoints (`/api/admin/`)

| Vulnerability | Endpoint | CWE |
|---------------|----------|-----|
| SSTI | `/api/admin/render-template` | CWE-1336 |
| Insecure Deserialization (Pickle) | `/api/admin/deserialize` | CWE-502 |
| YAML Deserialization | `/api/admin/deserialize` | CWE-502 |
| Information Exposure | `/api/admin/config` | CWE-200 |
| Command Injection | `/api/admin/backup` | CWE-78 |
| Sensitive Data Exposure | `/api/admin/config` | CWE-200 |

### 🔧 Configuration Issues

| Issue | Location | CWE |
|-------|----------|-----|
| Hardcoded Secrets | `.env`, `app.py` | CWE-798 |
| Debug Mode Enabled | `app.py` | CWE-489 |
| Weak Secret Key | `app.py` | CWE-321 |
| Database Credentials in Code | `.env` | CWE-798 |
| API Keys in Environment | `.env` | CWE-798 |

## Workshop Exercises

### Exercise 1: Use Security Review Agent
```
@Security Review Agent Review samples/python/app.py for security vulnerabilities
```

### Exercise 2: Use Code Review Agent
```
@Code Review Agent Review samples/python/models.py for code quality issues
```

### Exercise 3: Test SQL Injection
```bash
curl -X POST http://localhost:5001/api/users/login \
  -H "Content-Type: application/json" \
  -d '{"username": "admin'\'' OR '\''1'\''='\''1", "password": "anything"}'
```

### Exercise 4: Test Path Traversal
```bash
curl "http://localhost:5001/api/files/download?filename=../../../etc/passwd"
```

### Exercise 5: Test SSTI
```bash
curl -X POST http://localhost:5001/api/admin/render-template \
  -H "Content-Type: application/json" \
  -d '{"template": "{{ config }}", "data": {}}'
```

### Exercise 6: Test Command Injection
```bash
curl -X POST http://localhost:5001/api/files/process \
  -H "Content-Type: application/json" \
  -d '{"filename": "test.txt; whoami", "operation": "cat"}'
```

## Pre-seeded Data

The application automatically seeds test data:

### Users
| Username | Password | Role | Credit Card |
|----------|----------|------|-------------|
| admin | admin123 | admin | 4111-1111-1111-1111 |
| john_doe | password123 | user | 4222-2222-2222-2222 |
| jane_smith | jane2024 | user | - |

### Products
| Name | Price | Stock |
|------|-------|-------|
| Laptop Pro X1 | $1,299.99 | 50 |
| Wireless Mouse | $29.99 | 200 |
| USB-C Hub | $49.99 | 100 |

## Technology Stack

- **Python**: 3.10+
- **Flask**: 3.0.0
- **SQLAlchemy**: 2.0.23
- **Flasgger**: Swagger UI integration
- **SQLite**: In-memory database
- **lxml**: XML parsing (vulnerable)
- **requests**: HTTP client (for SSRF demo)

## ⚠️ Security Notice

This application is **INTENTIONALLY VULNERABLE** and should:
- ❌ Never be deployed to production
- ❌ Never be exposed to the internet
- ❌ Never contain real credentials
- ✅ Only be used for educational purposes
- ✅ Only be run in isolated environments

## Common Python Security Issues Demonstrated

1. **Raw SQL Queries** - Use SQLAlchemy ORM instead of raw SQL
2. **Command Injection** - Never use `os.system()` or `subprocess.run(shell=True)` with user input
3. **Pickle Deserialization** - Never deserialize untrusted data with pickle
4. **YAML unsafe_load** - Always use `yaml.safe_load()` instead of `yaml.load()`
5. **eval()** - Never use eval with user input
6. **Template Injection** - Use proper templating with escaping
7. **MD5 for Passwords** - Use bcrypt or Argon2 instead
8. **Hardcoded Secrets** - Use environment variables and secret management

## License

Educational use only. Part of GitHub Copilot Custom Agents Workshop.
