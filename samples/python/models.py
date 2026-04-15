"""
SecureShop Python API - Models
⚠️ INTENTIONALLY VULNERABLE CODE FOR WORKSHOP
"""

from datetime import datetime
from flask_sqlalchemy import SQLAlchemy

db = SQLAlchemy()


class User(db.Model):
    """User model - stores user accounts"""
    __tablename__ = 'users'
    
    id = db.Column(db.Integer, primary_key=True)
    username = db.Column(db.String(50), unique=True, nullable=False)
    email = db.Column(db.String(100), unique=True, nullable=False)
    # ⚠️ Issue: Password stored in plain text (should be hashed)
    password = db.Column(db.String(100), nullable=False)
    role = db.Column(db.String(20), default='user')
    # ⚠️ Issue: Sensitive data stored without encryption
    credit_card = db.Column(db.String(20), nullable=True)
    ssn = db.Column(db.String(11), nullable=True)
    created_at = db.Column(db.DateTime, default=datetime.utcnow)
    is_active = db.Column(db.Boolean, default=True)
    
    orders = db.relationship('Order', backref='user', lazy=True)
    
    def to_dict(self, include_sensitive=False):
        """Convert to dictionary"""
        result = {
            'id': self.id,
            'username': self.username,
            'email': self.email,
            'role': self.role,
            'created_at': self.created_at.isoformat() if self.created_at else None,
            'is_active': self.is_active
        }
        # ⚠️ Issue: Exposing sensitive data based on flag
        if include_sensitive:
            result['credit_card'] = self.credit_card
            result['ssn'] = self.ssn
            result['password'] = self.password  # Never do this!
        return result


class Product(db.Model):
    """Product model - stores product information"""
    __tablename__ = 'products'
    
    id = db.Column(db.Integer, primary_key=True)
    name = db.Column(db.String(100), nullable=False)
    description = db.Column(db.Text, nullable=True)
    price = db.Column(db.Float, nullable=False)
    stock = db.Column(db.Integer, default=0)
    image_url = db.Column(db.String(255), nullable=True)
    category = db.Column(db.String(50), nullable=True)
    created_at = db.Column(db.DateTime, default=datetime.utcnow)
    is_active = db.Column(db.Boolean, default=True)
    
    def to_dict(self):
        return {
            'id': self.id,
            'name': self.name,
            'description': self.description,
            'price': self.price,
            'stock': self.stock,
            'image_url': self.image_url,
            'category': self.category,
            'created_at': self.created_at.isoformat() if self.created_at else None,
            'is_active': self.is_active
        }


class Order(db.Model):
    """Order model - stores customer orders"""
    __tablename__ = 'orders'
    
    id = db.Column(db.Integer, primary_key=True)
    user_id = db.Column(db.Integer, db.ForeignKey('users.id'), nullable=False)
    product_id = db.Column(db.Integer, db.ForeignKey('products.id'), nullable=False)
    quantity = db.Column(db.Integer, nullable=False)
    total_price = db.Column(db.Float, nullable=False)
    status = db.Column(db.String(20), default='pending')
    shipping_address = db.Column(db.Text, nullable=True)
    # ⚠️ Issue: Storing payment info in plain text
    payment_method = db.Column(db.String(50), nullable=True)
    card_number = db.Column(db.String(20), nullable=True)
    created_at = db.Column(db.DateTime, default=datetime.utcnow)
    
    product = db.relationship('Product', backref='orders')
    
    def to_dict(self):
        return {
            'id': self.id,
            'user_id': self.user_id,
            'product_id': self.product_id,
            'quantity': self.quantity,
            'total_price': self.total_price,
            'status': self.status,
            'shipping_address': self.shipping_address,
            'payment_method': self.payment_method,
            # ⚠️ Issue: Exposing card number in response
            'card_number': self.card_number,
            'created_at': self.created_at.isoformat() if self.created_at else None
        }


class AuditLog(db.Model):
    """Audit log for tracking actions"""
    __tablename__ = 'audit_logs'
    
    id = db.Column(db.Integer, primary_key=True)
    action = db.Column(db.String(50), nullable=False)
    entity_type = db.Column(db.String(50), nullable=False)
    entity_id = db.Column(db.Integer, nullable=True)
    user_id = db.Column(db.Integer, nullable=True)
    # ⚠️ Issue: Storing sensitive data in logs
    details = db.Column(db.Text, nullable=True)
    ip_address = db.Column(db.String(45), nullable=True)
    timestamp = db.Column(db.DateTime, default=datetime.utcnow)


def seed_database():
    """Seed initial data"""
    # Check if data already exists
    if User.query.first() is not None:
        return
    
    # Create users with weak/predictable passwords
    users = [
        User(
            username='admin',
            email='admin@secureshop.com',
            password='admin123',  # ⚠️ Weak password
            role='admin',
            credit_card='4111-1111-1111-1111',
            ssn='123-45-6789'
        ),
        User(
            username='john_doe',
            email='john@example.com',
            password='password123',  # ⚠️ Common password
            role='user',
            credit_card='4222-2222-2222-2222'
        ),
        User(
            username='jane_smith',
            email='jane@example.com',
            password='jane2024',  # ⚠️ Predictable password
            role='user'
        ),
    ]
    
    products = [
        Product(
            name='Laptop Pro X1',
            description='High-performance laptop',
            price=1299.99,
            stock=50,
            category='Electronics'
        ),
        Product(
            name='Wireless Mouse',
            description='Ergonomic wireless mouse',
            price=29.99,
            stock=200,
            category='Electronics'
        ),
        Product(
            name='USB-C Hub',
            description='7-in-1 USB-C hub',
            price=49.99,
            stock=100,
            category='Accessories'
        ),
    ]
    
    for user in users:
        db.session.add(user)
    for product in products:
        db.session.add(product)
    
    db.session.commit()
    print("Database seeded successfully!")
