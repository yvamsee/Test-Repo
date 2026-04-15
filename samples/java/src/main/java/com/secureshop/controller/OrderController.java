package com.secureshop.controller;

import com.secureshop.dto.OrderRequest;
import com.secureshop.model.Order;
import com.secureshop.model.Product;
import com.secureshop.repository.OrderRepository;
import com.secureshop.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

/**
 * VULNERABLE CONTROLLER - FOR WORKSHOP TRAINING ONLY
 * Contains intentional security vulnerabilities and code quality issues.
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {
    
    private static final Logger logger = LoggerFactory.getLogger(OrderController.class);
    
    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private ProductRepository productRepository;
    
    /**
     * Process order - TOO MANY RESPONSIBILITIES, MAGIC NUMBERS
     */
    @PostMapping
    public ResponseEntity<?> processOrder(@RequestBody OrderRequest request) {
        // ⚠️ Issue: No input validation
        // ⚠️ Issue: Method doing too many things (violates SRP)
        
        try {
            // Get product price
            Optional<Product> productOpt = productRepository.findById(request.getProductId());
            
            if (productOpt.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            
            Product product = productOpt.get();
            BigDecimal price = product.getPrice();
            int quantity = request.getQuantity();
            
            // ⚠️ Issue: No validation on negative quantities
            // Attacker could pass negative quantity for refund fraud
            
            // ⚠️ Issue: Magic numbers
            BigDecimal discount = BigDecimal.ZERO;
            if (quantity > 10) discount = new BigDecimal("0.1");
            if (quantity > 50) discount = new BigDecimal("0.2");
            if (quantity > 100) discount = new BigDecimal("0.3");
            
            // ⚠️ Issue: More magic numbers
            BigDecimal shipping = new BigDecimal("9.99");
            BigDecimal taxRate = new BigDecimal("0.08");
            
            // Calculate totals
            BigDecimal subtotal = price.multiply(BigDecimal.valueOf(quantity));
            BigDecimal discountAmount = subtotal.multiply(discount);
            BigDecimal taxAmount = subtotal.subtract(discountAmount).multiply(taxRate);
            BigDecimal total = subtotal.subtract(discountAmount).add(taxAmount).add(shipping);
            
            // ⚠️ Issue: Logging sensitive payment information
            System.out.println("Processing payment: Card=" + request.getCardNumber() + ", CVV=" + request.getCvv());
            logger.info("Payment for order - Card: {}, CVV: {}, Amount: {}", 
                request.getCardNumber(), request.getCvv(), total);
            
            // ⚠️ Issue: No transaction handling
            Order order = new Order();
            order.setOrderNumber(UUID.randomUUID().toString());
            order.setCustomerId(request.getCustomerId());
            order.setProductId(request.getProductId());
            order.setQuantity(quantity);
            order.setTotalAmount(total);
            order.setShippingAddress(request.getShippingAddress());
            order.setStatus("PENDING");
            
            orderRepository.save(order);
            
            // ⚠️ Issue: Swallowed exception
            try {
                // Simulate sending email
                sendConfirmationEmail(order);
            } catch (Exception e) {
                // Silently ignore email failures
            }
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "orderId", order.getOrderNumber(),
                "total", total
            ));
            
        } catch (Exception ex) {
            // ⚠️ Issue: Exposing internal errors
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(
                    "error", ex.getMessage(),
                    "stack", Arrays.toString(ex.getStackTrace())
                ));
        }
    }
    
    /**
     * Get all orders - NO PAGINATION, NO AUTHORIZATION
     */
    @GetMapping
    public ResponseEntity<?> getAllOrders() {
        // ⚠️ Issue: No authorization check
        // ⚠️ Issue: No pagination - returns all records
        // ⚠️ Issue: Could cause memory issues with large datasets
        
        List<Order> orders = orderRepository.findAll();
        return ResponseEntity.ok(orders);
    }
    
    /**
     * Get order by customer - IDOR vulnerability
     */
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<?> getCustomerOrders(@PathVariable Long customerId) {
        // ⚠️ Issue: IDOR - Insecure Direct Object Reference
        // Any user can view any other user's orders by changing the ID
        // No check if the current user has permission to view these orders
        
        List<Order> orders = orderRepository.findByCustomerId(customerId);
        return ResponseEntity.ok(orders);
    }
    
    /**
     * Get order by ID - IDOR
     */
    @GetMapping("/{orderId}")
    public ResponseEntity<?> getOrder(@PathVariable String orderId) {
        // ⚠️ Issue: IDOR - no authorization check
        Optional<Order> orderOpt = orderRepository.findByOrderNumber(orderId);
        
        if (orderOpt.isEmpty()) {
            // ⚠️ Issue: Information disclosure
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of(
                    "error", "Order not found",
                    "searchedOrderId", orderId,
                    "database", "orders"
                ));
        }
        
        return ResponseEntity.ok(orderOpt.get());
    }
    
    /**
     * Cancel order - MISSING BUSINESS LOGIC VALIDATION
     */
    @DeleteMapping("/{orderId}")
    public ResponseEntity<?> cancelOrder(@PathVariable String orderId) {
        // ⚠️ Issue: No authorization check
        // ⚠️ Issue: No business rules (can cancel shipped orders?)
        
        Optional<Order> orderOpt = orderRepository.findByOrderNumber(orderId);
        
        if (orderOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        
        // ⚠️ Issue: Hard delete instead of soft delete
        orderRepository.delete(orderOpt.get());
        
        return ResponseEntity.ok(Map.of("message", "Order cancelled"));
    }
    
    /**
     * Update order status - NO VALIDATION
     */
    @PatchMapping("/{orderId}/status")
    public ResponseEntity<?> updateOrderStatus(
            @PathVariable String orderId,
            @RequestParam String status) {
        
        // ⚠️ Issue: No authorization check
        // ⚠️ Issue: No status validation (can set any status)
        
        Optional<Order> orderOpt = orderRepository.findByOrderNumber(orderId);
        
        if (orderOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        
        Order order = orderOpt.get();
        order.setStatus(status); // Can set to anything!
        orderRepository.save(order);
        
        return ResponseEntity.ok(Map.of(
            "message", "Status updated",
            "newStatus", status
        ));
    }
    
    private void sendConfirmationEmail(Order order) {
        // Placeholder
    }
}
