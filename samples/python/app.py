"""
SecureShop Python API - Main Application
⚠️ INTENTIONALLY VULNERABLE CODE FOR WORKSHOP

This Flask application contains intentional security vulnerabilities
for educational purposes. DO NOT use in production!

Vulnerabilities included:
- SQL Injection
- Command Injection
- Path Traversal
- SSTI (Server-Side Template Injection)
- Insecure Deserialization
- Weak Cryptography
- Hardcoded Secrets
- Missing Authentication
- IDOR (Insecure Direct Object Reference)
- SSRF (Server-Side Request Forgery)
- XXE (XML External Entity)
"""

import os
import sys
import pickle
import hashlib
import subprocess
import requests
import yaml
from functools import wraps
from flask import Flask, request, jsonify, render_template_string, send_file, abort
from flasgger import Swagger
from dotenv import load_dotenv
from lxml import etree

# Load environment variables
load_dotenv()

# Initialize Flask app
app = Flask(__name__)

# ⚠️ Issue: Debug mode enabled in production
app.debug = True

# ⚠️ Issue: Weak secret key from environment or hardcoded fallback
app.secret_key = os.getenv('SECRET_KEY', 'fallback-secret-key')

# Database configuration
app.config['SQLALCHEMY_DATABASE_URI'] = os.getenv('DATABASE_URL', 'sqlite:///secureshop.db')
app.config['SQLALCHEMY_TRACK_MODIFICATIONS'] = False

# Initialize database
from models import db, User, Product, Order, AuditLog, seed_database
db.init_app(app)

# Swagger configuration
swagger_config = {
    "headers": [],
    "specs": [
        {
            "endpoint": 'apispec',
            "route": '/apispec.json',
            "rule_filter": lambda rule: True,
            "model_filter": lambda tag: True,
        }
    ],
    "static_url_path": "/flasgger_static",
    "swagger_ui": True,
    "specs_route": "/swagger/"
}
swagger = Swagger(app, config=swagger_config)

# ⚠️ Issue: Hardcoded API keys
INTERNAL_API_KEY = "sk-internal-12345-abcdef"
ADMIN_BACKDOOR_KEY = "backdoor-admin-access-2024"


def log_action(action, entity_type, entity_id=None, user_id=None, details=None):
    """Log an action - ⚠️ Issue: Logs sensitive data"""
    log = AuditLog(
        action=action,
        entity_type=entity_type,
        entity_id=entity_id,
        user_id=user_id,
        details=details,  # May contain sensitive data
        ip_address=request.remote_addr
    )
    db.session.add(log)
    db.session.commit()


# ============================================================================
# USER ENDPOINTS - Contains SQL Injection, Weak Auth, User Enumeration
# ============================================================================

@app.route('/api/users/login', methods=['POST'])
def login():
    """
    User login endpoint
    ---
    tags:
      - Users
    parameters:
      - in: body
        name: body
        schema:
          type: object
          properties:
            username:
              type: string
            password:
              type: string
    responses:
      200:
        description: Login successful
    """
    data = request.get_json()
    username = data.get('username', '')
    password = data.get('password', '')
    
    # ⚠️ Issue: SQL Injection vulnerability - using raw SQL with string formatting
    from sqlalchemy import text
    query = text(f"SELECT * FROM users WHERE username = '{username}' AND password = '{password}'")
    result = db.session.execute(query)
    user = result.fetchone()
    
    if user:
        # ⚠️ Issue: Logging password in plain text
        log_action('LOGIN', 'User', user[0], user[0], f"User logged in with password: {password}")
        return jsonify({
            'message': 'Login successful',
            'user_id': user[0],
            'username': user[1],
            'role': user[4]
        })
    
    # ⚠️ Issue: User enumeration - different messages for invalid user vs wrong password
    user_check = db.session.execute(text(f"SELECT * FROM users WHERE username = '{username}'"))
    if user_check.fetchone():
        return jsonify({'error': 'Invalid password'}), 401
    return jsonify({'error': 'User not found'}), 404


@app.route('/api/users/register', methods=['POST'])
def register():
    """
    Register new user
    ---
    tags:
      - Users
    parameters:
      - in: body
        name: body
        schema:
          type: object
          properties:
            username:
              type: string
            email:
              type: string
            password:
              type: string
    responses:
      201:
        description: User created
    """
    data = request.get_json()
    username = data.get('username')
    email = data.get('email')
    password = data.get('password')
    
    # ⚠️ Issue: No input validation
    # ⚠️ Issue: No password strength requirements
    # ⚠️ Issue: Password stored without hashing
    
    user = User(
        username=username,
        email=email,
        password=password  # Storing plain text password!
    )
    
    db.session.add(user)
    db.session.commit()
    
    # ⚠️ Issue: Returning password in response
    return jsonify({
        'message': 'User created successfully',
        'user': user.to_dict(include_sensitive=True)
    }), 201


@app.route('/api/users/<int:user_id>', methods=['GET'])
def get_user(user_id):
    """
    Get user by ID
    ---
    tags:
      - Users
    parameters:
      - name: user_id
        in: path
        type: integer
        required: true
    responses:
      200:
        description: User details
    """
    # ⚠️ Issue: No authentication required
    # ⚠️ Issue: IDOR - Any user can access any other user's data
    user = User.query.get(user_id)
    if not user:
        return jsonify({'error': 'User not found'}), 404
    
    # ⚠️ Issue: Exposing sensitive data
    return jsonify(user.to_dict(include_sensitive=True))


@app.route('/api/users/search', methods=['GET'])
def search_users():
    """
    Search users
    ---
    tags:
      - Users
    parameters:
      - name: q
        in: query
        type: string
        required: true
    responses:
      200:
        description: Search results
    """
    query = request.args.get('q', '')
    
    # ⚠️ Issue: SQL Injection via LIKE clause
    from sqlalchemy import text
    sql = text(f"SELECT * FROM users WHERE username LIKE '%{query}%' OR email LIKE '%{query}%'")
    results = db.session.execute(sql)
    
    users = []
    for row in results:
        users.append({
            'id': row[0],
            'username': row[1],
            'email': row[2],
            'password': row[3],  # ⚠️ Exposing password!
            'role': row[4]
        })
    
    return jsonify(users)


@app.route('/api/users/hash-password', methods=['POST'])
def hash_password():
    """
    Hash a password (insecurely)
    ---
    tags:
      - Users
    parameters:
      - in: body
        name: body
        schema:
          type: object
          properties:
            password:
              type: string
    responses:
      200:
        description: Hashed password
    """
    data = request.get_json()
    password = data.get('password', '')
    
    # ⚠️ Issue: Using MD5 for password hashing (cryptographically broken)
    hashed = hashlib.md5(password.encode()).hexdigest()
    
    return jsonify({
        'original': password,  # ⚠️ Never return original password
        'hashed': hashed,
        'algorithm': 'MD5'  # ⚠️ Weak algorithm
    })


# ============================================================================
# FILE ENDPOINTS - Contains Path Traversal, Command Injection, SSRF
# ============================================================================

@app.route('/api/files/download', methods=['GET'])
def download_file():
    """
    Download a file
    ---
    tags:
      - Files
    parameters:
      - name: filename
        in: query
        type: string
        required: true
    responses:
      200:
        description: File content
    """
    filename = request.args.get('filename', '')
    
    # ⚠️ Issue: Path Traversal - no validation of filename
    # Attackers can use ../../../etc/passwd
    base_path = os.path.join(os.getcwd(), 'uploads')
    file_path = os.path.join(base_path, filename)
    
    # ⚠️ No check if file_path is within base_path
    if os.path.exists(file_path):
        return send_file(file_path)
    
    return jsonify({'error': 'File not found'}), 404


@app.route('/api/files/process', methods=['POST'])
def process_file():
    """
    Process a file with system command
    ---
    tags:
      - Files
    parameters:
      - in: body
        name: body
        schema:
          type: object
          properties:
            filename:
              type: string
            operation:
              type: string
    responses:
      200:
        description: Processing result
    """
    data = request.get_json()
    filename = data.get('filename', '')
    operation = data.get('operation', 'cat')
    
    # ⚠️ Issue: Command Injection - unsanitized input passed to shell
    command = f"{operation} {filename}"
    
    try:
        # ⚠️ Issue: Using shell=True with user input
        result = subprocess.run(
            command,
            shell=True,
            capture_output=True,
            text=True
        )
        return jsonify({
            'command': command,  # ⚠️ Exposing executed command
            'stdout': result.stdout,
            'stderr': result.stderr,
            'returncode': result.returncode
        })
    except Exception as e:
        return jsonify({'error': str(e)}), 500


@app.route('/api/files/exec', methods=['POST'])
def exec_command():
    """
    Execute arbitrary command (admin only - but not really)
    ---
    tags:
      - Files
    parameters:
      - in: body
        name: body
        schema:
          type: object
          properties:
            cmd:
              type: string
    responses:
      200:
        description: Command output
    """
    data = request.get_json()
    cmd = data.get('cmd', '')
    
    # ⚠️ Issue: os.system with arbitrary user input
    exit_code = os.system(cmd)
    
    # ⚠️ Also vulnerable: using eval
    if 'calc' in data:
        expression = data.get('calc')
        # ⚠️ Issue: Code Injection via eval
        result = eval(expression)
        return jsonify({'calc_result': result, 'exit_code': exit_code})
    
    return jsonify({'exit_code': exit_code})


@app.route('/api/files/fetch-url', methods=['POST'])
def fetch_url():
    """
    Fetch content from URL
    ---
    tags:
      - Files
    parameters:
      - in: body
        name: body
        schema:
          type: object
          properties:
            url:
              type: string
    responses:
      200:
        description: URL content
    """
    data = request.get_json()
    url = data.get('url', '')
    
    # ⚠️ Issue: SSRF - No URL validation
    # Attackers can access internal services: http://localhost:8080/admin
    # Or cloud metadata: http://169.254.169.254/latest/meta-data/
    try:
        response = requests.get(url, timeout=10)
        return jsonify({
            'url': url,
            'status_code': response.status_code,
            'content': response.text[:5000],  # Truncate large responses
            'headers': dict(response.headers)
        })
    except Exception as e:
        return jsonify({'error': str(e)}), 500


@app.route('/api/files/parse-xml', methods=['POST'])
def parse_xml():
    """
    Parse XML content
    ---
    tags:
      - Files
    parameters:
      - in: body
        name: body
        schema:
          type: object
          properties:
            xml:
              type: string
    responses:
      200:
        description: Parsed XML
    """
    data = request.get_json()
    xml_content = data.get('xml', '')
    
    try:
        # ⚠️ Issue: XXE (XML External Entity) vulnerability
        # Parser resolves external entities by default
        parser = etree.XMLParser(resolve_entities=True)
        root = etree.fromstring(xml_content.encode(), parser)
        
        return jsonify({
            'tag': root.tag,
            'text': root.text,
            'children': [child.tag for child in root]
        })
    except Exception as e:
        return jsonify({'error': str(e)}), 500


# ============================================================================
# ORDER ENDPOINTS - Contains IDOR, Mass Assignment, Business Logic Flaws
# ============================================================================

@app.route('/api/orders', methods=['POST'])
def create_order():
    """
    Create a new order
    ---
    tags:
      - Orders
    parameters:
      - in: body
        name: body
        schema:
          type: object
          properties:
            user_id:
              type: integer
            product_id:
              type: integer
            quantity:
              type: integer
    responses:
      201:
        description: Order created
    """
    data = request.get_json()
    
    # ⚠️ Issue: No authentication - anyone can create orders for any user
    user_id = data.get('user_id')
    product_id = data.get('product_id')
    quantity = data.get('quantity', 1)
    
    product = Product.query.get(product_id)
    if not product:
        return jsonify({'error': 'Product not found'}), 404
    
    # ⚠️ Issue: No stock validation
    # ⚠️ Issue: Race condition - no locking
    total_price = product.price * quantity
    
    # ⚠️ Issue: Mass assignment - accepting any field from request
    order = Order(
        user_id=user_id,
        product_id=product_id,
        quantity=quantity,
        total_price=data.get('total_price', total_price),  # ⚠️ Client can override price!
        status=data.get('status', 'pending'),  # ⚠️ Client can set status!
        card_number=data.get('card_number')
    )
    
    db.session.add(order)
    db.session.commit()
    
    # ⚠️ Issue: Logging sensitive payment info
    log_action('CREATE_ORDER', 'Order', order.id, user_id, 
               f"Order created with card: {order.card_number}")
    
    return jsonify(order.to_dict()), 201


@app.route('/api/orders/<int:order_id>', methods=['GET'])
def get_order(order_id):
    """
    Get order by ID
    ---
    tags:
      - Orders
    parameters:
      - name: order_id
        in: path
        type: integer
        required: true
    responses:
      200:
        description: Order details
    """
    # ⚠️ Issue: IDOR - No authorization check
    order = Order.query.get(order_id)
    if not order:
        return jsonify({'error': 'Order not found'}), 404
    
    return jsonify(order.to_dict())


@app.route('/api/orders/<int:order_id>', methods=['PUT'])
def update_order(order_id):
    """
    Update order
    ---
    tags:
      - Orders
    parameters:
      - name: order_id
        in: path
        type: integer
        required: true
      - in: body
        name: body
        schema:
          type: object
    responses:
      200:
        description: Order updated
    """
    order = Order.query.get(order_id)
    if not order:
        return jsonify({'error': 'Order not found'}), 404
    
    data = request.get_json()
    
    # ⚠️ Issue: Mass assignment - updating all fields from request
    for key, value in data.items():
        if hasattr(order, key):
            setattr(order, key, value)
    
    db.session.commit()
    return jsonify(order.to_dict())


@app.route('/api/orders/apply-discount', methods=['POST'])
def apply_discount():
    """
    Apply discount code
    ---
    tags:
      - Orders
    parameters:
      - in: body
        name: body
        schema:
          type: object
          properties:
            order_id:
              type: integer
            discount_code:
              type: string
    responses:
      200:
        description: Discount applied
    """
    data = request.get_json()
    order_id = data.get('order_id')
    discount_code = data.get('discount_code', '')
    
    order = Order.query.get(order_id)
    if not order:
        return jsonify({'error': 'Order not found'}), 404
    
    # ⚠️ Issue: Hardcoded discount codes
    discounts = {
        'SAVE10': 0.10,
        'SAVE20': 0.20,
        'EMPLOYEE50': 0.50,
        'ADMIN100': 1.00,  # ⚠️ Free orders!
        ADMIN_BACKDOOR_KEY: 1.00  # ⚠️ Backdoor
    }
    
    if discount_code in discounts:
        # ⚠️ Issue: No check for already applied discounts
        # ⚠️ Issue: Can apply multiple times
        discount_amount = order.total_price * discounts[discount_code]
        order.total_price -= discount_amount
        
        # ⚠️ Issue: Negative prices possible
        db.session.commit()
        
        return jsonify({
            'message': 'Discount applied',
            'discount_percentage': discounts[discount_code] * 100,
            'new_total': order.total_price
        })
    
    return jsonify({'error': 'Invalid discount code'}), 400


# ============================================================================
# PRODUCT ENDPOINTS - Contains Mass Assignment, No Pagination
# ============================================================================

@app.route('/api/products', methods=['GET'])
def get_products():
    """
    Get all products
    ---
    tags:
      - Products
    responses:
      200:
        description: List of products
    """
    # ⚠️ Issue: No pagination - returns all products
    products = Product.query.all()
    return jsonify([p.to_dict() for p in products])


@app.route('/api/products', methods=['POST'])
def create_product():
    """
    Create a new product
    ---
    tags:
      - Products
    parameters:
      - in: body
        name: body
        schema:
          type: object
    responses:
      201:
        description: Product created
    """
    data = request.get_json()
    
    # ⚠️ Issue: No authentication for admin endpoint
    # ⚠️ Issue: Mass assignment
    product = Product()
    for key, value in data.items():
        if hasattr(product, key):
            setattr(product, key, value)
    
    db.session.add(product)
    db.session.commit()
    
    return jsonify(product.to_dict()), 201


@app.route('/api/products/<int:product_id>/update-stock', methods=['POST'])
def update_stock(product_id):
    """
    Update product stock
    ---
    tags:
      - Products
    parameters:
      - name: product_id
        in: path
        type: integer
        required: true
      - in: body
        name: body
        schema:
          type: object
          properties:
            quantity:
              type: integer
    responses:
      200:
        description: Stock updated
    """
    product = Product.query.get(product_id)
    if not product:
        return jsonify({'error': 'Product not found'}), 404
    
    data = request.get_json()
    quantity = data.get('quantity', 0)
    
    # ⚠️ Issue: Race condition - no database locking
    # ⚠️ Issue: No authentication
    # ⚠️ Issue: Can set negative stock
    product.stock += quantity
    db.session.commit()
    
    return jsonify(product.to_dict())


# ============================================================================
# ADMIN ENDPOINTS - Contains Template Injection, Deserialization
# ============================================================================

@app.route('/api/admin/render-template', methods=['POST'])
def render_custom_template():
    """
    Render custom template (admin only)
    ---
    tags:
      - Admin
    parameters:
      - in: body
        name: body
        schema:
          type: object
          properties:
            template:
              type: string
            data:
              type: object
    responses:
      200:
        description: Rendered template
    """
    data = request.get_json()
    template = data.get('template', '')
    template_data = data.get('data', {})
    
    # ⚠️ Issue: SSTI (Server-Side Template Injection)
    # Attackers can execute: {{ config }} or {{ ''.__class__.__mro__[2].__subclasses__() }}
    try:
        rendered = render_template_string(template, **template_data)
        return jsonify({'rendered': rendered})
    except Exception as e:
        return jsonify({'error': str(e)}), 500


@app.route('/api/admin/deserialize', methods=['POST'])
def deserialize_data():
    """
    Deserialize data (admin only)
    ---
    tags:
      - Admin
    parameters:
      - in: body
        name: body
        schema:
          type: object
          properties:
            data:
              type: string
            format:
              type: string
    responses:
      200:
        description: Deserialized data
    """
    data = request.get_json()
    serialized_data = data.get('data', '')
    data_format = data.get('format', 'pickle')
    
    try:
        if data_format == 'pickle':
            # ⚠️ Issue: Insecure deserialization with pickle
            import base64
            obj = pickle.loads(base64.b64decode(serialized_data))
            return jsonify({'result': str(obj)})
        
        elif data_format == 'yaml':
            # ⚠️ Issue: YAML deserialization with unsafe loader
            obj = yaml.load(serialized_data, Loader=yaml.Loader)  # ⚠️ Should use yaml.safe_load
            return jsonify({'result': str(obj)})
        
        else:
            return jsonify({'error': 'Unknown format'}), 400
            
    except Exception as e:
        return jsonify({'error': str(e)}), 500


@app.route('/api/admin/config', methods=['GET'])
def get_config():
    """
    Get application configuration
    ---
    tags:
      - Admin
    responses:
      200:
        description: Current configuration
    """
    # ⚠️ Issue: Exposing sensitive configuration
    return jsonify({
        'debug': app.debug,
        'secret_key': app.secret_key,  # ⚠️ Never expose!
        'database_url': app.config['SQLALCHEMY_DATABASE_URI'],
        'internal_api_key': INTERNAL_API_KEY,  # ⚠️ Never expose!
        'environment': os.environ.get('FLASK_ENV'),
        # ⚠️ Issue: Exposing all environment variables
        'env_vars': {k: v for k, v in os.environ.items() if 'KEY' in k or 'SECRET' in k or 'PASSWORD' in k}
    })


@app.route('/api/admin/backup', methods=['GET'])
def create_backup():
    """
    Create database backup
    ---
    tags:
      - Admin
    parameters:
      - name: path
        in: query
        type: string
    responses:
      200:
        description: Backup created
    """
    backup_path = request.args.get('path', '/tmp/backup.sql')
    
    # ⚠️ Issue: Path traversal and command injection
    command = f"sqlite3 secureshop.db .dump > {backup_path}"
    os.system(command)
    
    return jsonify({
        'message': 'Backup created',
        'path': backup_path,
        'command': command  # ⚠️ Exposing executed command
    })


# ============================================================================
# APPLICATION STARTUP
# ============================================================================

@app.route('/')
def index():
    """Home page"""
    return jsonify({
        'name': 'SecureShop API',
        'version': '1.0.0',
        'description': 'E-Commerce API - VULNERABLE FOR WORKSHOP',
        'swagger': '/swagger/',
        'endpoints': {
            'users': '/api/users/',
            'products': '/api/products/',
            'orders': '/api/orders/',
            'files': '/api/files/',
            'admin': '/api/admin/'
        }
    })


@app.route('/health')
def health():
    """Health check endpoint"""
    return jsonify({'status': 'healthy'})


# Create tables and seed data
with app.app_context():
    db.create_all()
    seed_database()


if __name__ == '__main__':
    host = os.getenv('HOST', '0.0.0.0')
    port = int(os.getenv('PORT', 5001))
    
    print(f"""
    ╔══════════════════════════════════════════════════════════════╗
    ║          SecureShop Python API - VULNERABLE                  ║
    ║          ⚠️  FOR WORKSHOP/EDUCATIONAL USE ONLY ⚠️            ║
    ╠══════════════════════════════════════════════════════════════╣
    ║  Server: http://{host}:{port}                                
    ║  Swagger: http://localhost:{port}/swagger/                   
    ╚══════════════════════════════════════════════════════════════╝
    """)
    
    # ⚠️ Issue: Running on all interfaces with debug mode
    app.run(host=host, port=port, debug=True)
