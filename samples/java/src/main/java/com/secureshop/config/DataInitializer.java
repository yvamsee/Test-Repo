package com.secureshop.config;

import com.secureshop.model.Order;
import com.secureshop.model.Product;
import com.secureshop.model.User;
import com.secureshop.repository.OrderRepository;
import com.secureshop.repository.ProductRepository;
import com.secureshop.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Database initializer with seed data
 * ⚠️ Contains intentionally weak passwords for demo purposes
 */
@Component
public class DataInitializer implements CommandLineRunner {
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private ProductRepository productRepository;
    
    @Autowired
    private OrderRepository orderRepository;
    
    @Override
    public void run(String... args) {
        // Seed Users
        if (userRepository.count() == 0) {
            // ⚠️ Issue: Plain text passwords in seed data
            userRepository.save(new User("admin", "admin@secureshop.com", "admin123", "ADMIN"));
            userRepository.save(new User("john_doe", "john@example.com", "password123", "USER"));
            userRepository.save(new User("jane_smith", "jane@example.com", "jane2024", "USER"));
            
            System.out.println("Seeded 3 users");
        }
        
        // Seed Products
        if (productRepository.count() == 0) {
            productRepository.save(new Product(
                "Laptop Pro 15",
                "High-performance laptop for professionals",
                new BigDecimal("1299.99"),
                50,
                "Electronics"
            ));
            
            productRepository.save(new Product(
                "Wireless Mouse",
                "Ergonomic wireless mouse with long battery life",
                new BigDecimal("29.99"),
                200,
                "Accessories"
            ));
            
            productRepository.save(new Product(
                "USB-C Hub",
                "7-in-1 USB-C hub with HDMI, USB 3.0, and card reader",
                new BigDecimal("49.99"),
                150,
                "Accessories"
            ));
            
            productRepository.save(new Product(
                "Mechanical Keyboard",
                "RGB mechanical keyboard with Cherry MX switches",
                new BigDecimal("149.99"),
                75,
                "Accessories"
            ));
            
            System.out.println("Seeded 4 products");
        }
        
        // Seed a sample order
        if (orderRepository.count() == 0) {
            Order order = new Order();
            order.setOrderNumber(UUID.randomUUID().toString());
            order.setCustomerId(2L);
            order.setProductId(1L);
            order.setQuantity(1);
            order.setTotalAmount(new BigDecimal("1299.99"));
            order.setShippingAddress("123 Main St, City, Country");
            order.setStatus("DELIVERED");
            
            orderRepository.save(order);
            
            System.out.println("Seeded 1 sample order");
        }
    }
}
