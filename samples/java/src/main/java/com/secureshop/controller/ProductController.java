package com.secureshop.controller;

import com.secureshop.model.Product;
import com.secureshop.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

/**
 * VULNERABLE CONTROLLER - FOR WORKSHOP TRAINING ONLY
 * Contains race conditions, business logic flaws, and code quality issues.
 */
@RestController
@RequestMapping("/api/products")
public class ProductController {
    
    @Autowired
    private ProductRepository productRepository;
    
    // ⚠️ Issue: Global mutable state
    private static Map<String, Object> cache = new HashMap<>();
    
    // ⚠️ Issue: Magic numbers
    private static final int PAGE_SIZE = 100;
    private static final int MAX_DISCOUNT = 50;
    
    /**
     * Get all products - NO PAGINATION
     */
    @GetMapping
    public ResponseEntity<?> getProducts() {
        // ⚠️ Issue: No pagination - memory issues with large datasets
        List<Product> products = productRepository.findAll();
        return ResponseEntity.ok(products);
    }
    
    /**
     * Search products
     */
    @GetMapping("/search")
    public ResponseEntity<?> searchProducts(@RequestParam String query) {
        // ⚠️ Issue: No input validation
        
        if (query == null || query.trim().isEmpty()) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Query required"));
        }
        
        // ⚠️ Issue: Case-sensitive search, inefficient
        List<Product> products = productRepository.findByNameContaining(query);
        
        return ResponseEntity.ok(products);
    }
    
    /**
     * Get product - VERBOSE ERRORS
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getProduct(@PathVariable String id) {
        // ⚠️ Issue: No input validation
        try {
            Long productId = Long.parseLong(id);
            Optional<Product> productOpt = productRepository.findById(productId);
            
            if (productOpt.isEmpty()) {
                // ⚠️ Issue: Information disclosure
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                        "error", "Product not found",
                        "searchedId", id,
                        "database", "SecureShopDb",
                        "table", "products"
                    ));
            }
            
            return ResponseEntity.ok(productOpt.get());
            
        } catch (NumberFormatException ex) {
            // ⚠️ Issue: Exposing parsing error details
            return ResponseEntity.badRequest()
                .body(Map.of(
                    "error", "Invalid product ID format",
                    "provided", id,
                    "exception", ex.getMessage()
                ));
        }
    }
    
    /**
     * Calculate discount - BUSINESS LOGIC VULNERABILITY
     */
    @PostMapping("/calculate-discount")
    public ResponseEntity<?> calculateDiscount(@RequestBody DiscountRequest request) {
        // ⚠️ Issue: No validation on negative quantities
        // Attacker could pass negative quantity for refund fraud
        
        int quantity = request.getQuantity();
        BigDecimal price = request.getPrice();
        
        // ⚠️ Issue: Magic numbers
        BigDecimal discount = BigDecimal.ZERO;
        if (quantity > 10) discount = new BigDecimal("0.1");
        if (quantity > 50) discount = new BigDecimal("0.2");
        if (quantity > 100) discount = new BigDecimal("0.3");
        
        // ⚠️ Issue: No maximum discount cap
        // ⚠️ Issue: Negative quantity could result in negative total
        BigDecimal subtotal = price.multiply(BigDecimal.valueOf(quantity));
        BigDecimal discountAmount = subtotal.multiply(discount);
        BigDecimal total = subtotal.subtract(discountAmount);
        
        return ResponseEntity.ok(Map.of(
            "subtotal", subtotal,
            "discount", discount.multiply(BigDecimal.valueOf(100)) + "%",
            "discountAmount", discountAmount,
            "total", total
        ));
    }
    
    /**
     * Update inventory - RACE CONDITION
     */
    @PostMapping("/{id}/inventory")
    public ResponseEntity<?> updateInventory(
            @PathVariable Long id,
            @RequestBody InventoryUpdate update) {
        
        // ⚠️ Issue: Race condition - no locking mechanism
        // Two concurrent requests could oversell
        
        Optional<Product> productOpt = productRepository.findById(id);
        if (productOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        
        Product product = productOpt.get();
        
        // ⚠️ Issue: No validation that quantity doesn't go negative
        int newQuantity = product.getStockQuantity() + update.getQuantityChange();
        product.setStockQuantity(newQuantity);
        
        productRepository.save(product);
        
        return ResponseEntity.ok(Map.of("newQuantity", newQuantity));
    }
    
    /**
     * Create product - NO VALIDATION
     */
    @PostMapping
    public ResponseEntity<?> createProduct(@RequestBody Product product) {
        // ⚠️ Issue: No input validation
        // ⚠️ Issue: No authorization check
        // ⚠️ Issue: Accepts ID from client (should be auto-generated)
        
        Product saved = productRepository.save(product);
        return ResponseEntity.ok(saved);
    }
    
    /**
     * Delete product - NO AUTHORIZATION
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteProduct(@PathVariable Long id) {
        // ⚠️ Issue: No authorization check
        // ⚠️ Issue: Hard delete
        
        if (!productRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        
        productRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Product deleted"));
    }
    
    /**
     * Bulk update - PERFORMANCE ISSUE
     */
    @PostMapping("/bulk-update")
    public ResponseEntity<?> bulkUpdate(@RequestBody List<Product> products) {
        // ⚠️ Issue: No limit on batch size
        // ⚠️ Issue: Could cause memory exhaustion
        // ⚠️ Issue: Not using batch processing
        
        List<Product> updated = new ArrayList<>();
        for (Product product : products) {
            // ⚠️ Issue: N+1 problem - individual saves
            updated.add(productRepository.save(product));
        }
        
        return ResponseEntity.ok(Map.of(
            "message", "Updated " + updated.size() + " products",
            "products", updated
        ));
    }
    
    // Inner classes for request bodies
    public static class DiscountRequest {
        private int quantity;
        private BigDecimal price;
        
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
        public BigDecimal getPrice() { return price; }
        public void setPrice(BigDecimal price) { this.price = price; }
    }
    
    public static class InventoryUpdate {
        private int quantityChange;
        
        public int getQuantityChange() { return quantityChange; }
        public void setQuantityChange(int quantityChange) { this.quantityChange = quantityChange; }
    }
}
