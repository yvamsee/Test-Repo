package com.secureshop.controller;

import com.secureshop.dto.LoginRequest;
import com.secureshop.dto.RegisterRequest;
import com.secureshop.dto.UpdateProfileRequest;
import com.secureshop.model.User;
import com.secureshop.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/**
 * VULNERABLE CONTROLLER - FOR WORKSHOP TRAINING ONLY
 * This controller contains intentional security vulnerabilities and code quality issues
 * for educational purposes. DO NOT use in production!
 */
@RestController
@RequestMapping("/api/users")
public class UserController {
    
    private static final Logger logger = LoggerFactory.getLogger(UserController.class);
    
    @Autowired
    private UserRepository userRepository;
    
    @PersistenceContext
    private EntityManager entityManager;
    
    // ⚠️ Issue: Hardcoded credentials
    private static final String DB_HOST = "prod-db.secureshop.com";
    private static final String DB_USER = "admin";
    private static final String DB_PASSWORD = "SuperSecret123!";
    
    // ⚠️ Issue: Hardcoded API keys
    private static final String STRIPE_SECRET_KEY = "sk_live_abc123xyz789secretkey";
    private static final String AWS_ACCESS_KEY = "AKIAIOSFODNN7EXAMPLE";
    private static final String AWS_SECRET_KEY = "wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY";
    
    // ⚠️ Issue: Magic numbers
    private static final int MAX_CONNECTIONS = 100;
    private static final int TIMEOUT = 30000;
    
    /**
     * Get user by ID - VULNERABLE TO SQL INJECTION
     */
    @GetMapping("/{userId}")
    public ResponseEntity<?> getUser(@PathVariable String userId) {
        try {
            // ⚠️ Issue: SQL Injection vulnerability - string concatenation
            String queryStr = "SELECT u FROM User u WHERE u.id = " + userId;
            
            Query query = entityManager.createQuery(queryStr);
            
            @SuppressWarnings("unchecked")
            List<User> users = query.getResultList();
            
            if (users.isEmpty()) {
                // ⚠️ Issue: Information disclosure
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                        "error", "User not found",
                        "query", queryStr,
                        "searchedId", userId
                    ));
            }
            
            // ⚠️ Issue: Returning password in response
            return ResponseEntity.ok(users.get(0));
            
        } catch (Exception ex) {
            // ⚠️ Issue: Exposing stack trace
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(
                    "error", ex.getMessage(),
                    "stackTrace", Arrays.toString(ex.getStackTrace()),
                    "database", DB_HOST
                ));
        }
    }
    
    /**
     * Search users - VULNERABLE TO SQL INJECTION
     */
    @GetMapping("/search")
    public ResponseEntity<?> searchUsers(@RequestParam String searchTerm) {
        try {
            // ⚠️ Issue: SQL Injection via string concatenation
            String queryStr = "SELECT u FROM User u WHERE u.username LIKE '%" + searchTerm + "%'";
            
            Query query = entityManager.createQuery(queryStr);
            
            @SuppressWarnings("unchecked")
            List<User> users = query.getResultList();
            
            // ⚠️ Issue: Logging sensitive search terms
            logger.info("Search performed for term: " + searchTerm + " by user, found " + users.size() + " results");
            
            // ⚠️ Issue: Returning all user data including passwords
            return ResponseEntity.ok(users);
            
        } catch (Exception ex) {
            // ⚠️ Issue: Logging exception details
            logger.error("Search failed for term: " + searchTerm, ex);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", ex.getMessage()));
        }
    }
    
    /**
     * Login - MULTIPLE VULNERABILITIES
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request, HttpSession session) {
        try {
            // ⚠️ Issue: SQL Injection
            String queryStr = "SELECT u FROM User u WHERE u.username = '" + 
                request.getUsername() + "' AND u.password = '" + request.getPassword() + "'";
            
            // ⚠️ Issue: Plain text password comparison
            Optional<User> userOpt = userRepository.findByUsername(request.getUsername());
            
            if (userOpt.isEmpty()) {
                // ⚠️ Issue: User enumeration - different message
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "User does not exist"));
            }
            
            User user = userOpt.get();
            
            // ⚠️ Issue: Plain text password comparison
            if (!user.getPassword().equals(request.getPassword())) {
                // ⚠️ Issue: User enumeration - different message
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid password"));
            }
            
            // ⚠️ Issue: Session fixation - not regenerating session ID
            session.setAttribute("userId", user.getId());
            session.setAttribute("username", user.getUsername());
            session.setAttribute("isAuthenticated", true);
            
            // ⚠️ Issue: Logging credentials
            logger.info("User logged in: " + request.getUsername() + " with password: " + request.getPassword());
            System.out.println("Login successful for user: " + request.getUsername() + ", password: " + request.getPassword());
            
            return ResponseEntity.ok(Map.of(
                "message", "Login successful",
                "userId", user.getId(),
                "role", user.getRole(),
                "sessionId", session.getId()  // ⚠️ Issue: Exposing session ID
            ));
            
        } catch (Exception ex) {
            // ⚠️ Issue: Exposing stack trace
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(
                    "error", "Login failed: " + ex.getMessage(),
                    "stackTrace", Arrays.toString(ex.getStackTrace())
                ));
        }
    }
    
    /**
     * Register - WEAK VALIDATION AND STORAGE
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        // ⚠️ Issue: Weak password validation
        if (request.getPassword() == null || request.getPassword().length() < 4) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Password must be at least 4 characters"));
        }
        
        // ⚠️ Issue: No input sanitization
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        // ⚠️ Issue: Storing password with weak MD5 hash
        user.setPassword(hashPasswordMD5(request.getPassword()));
        user.setRole("USER");
        
        userRepository.save(user);
        
        // ⚠️ Issue: Logging sensitive information
        System.out.println("User registered: " + request.getUsername() + ", Password: " + request.getPassword());
        logger.info("New user registered: {}, Email: {}, Password hash: {}", 
            request.getUsername(), request.getEmail(), user.getPassword());
        
        return ResponseEntity.ok(Map.of(
            "message", "Registration successful",
            "userId", user.getId()
        ));
    }
    
    /**
     * Update profile - MISSING AUTHORIZATION
     */
    @PostMapping("/profile")  // ⚠️ Issue: Should be PUT or PATCH
    public ResponseEntity<?> updateProfile(@RequestBody UpdateProfileRequest request, HttpSession session) {
        // ⚠️ Issue: No proper authentication check
        Long userId = (Long) session.getAttribute("userId");
        
        // ⚠️ Issue: No null check properly handled
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Not authenticated"));
        }
        
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        
        User user = userOpt.get();
        
        // ⚠️ Issue: Mass assignment - accepting role from user input (privilege escalation)
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setRole(request.getRole()); // User can make themselves admin!
        
        userRepository.save(user);
        
        return ResponseEntity.ok(Map.of("message", "Profile updated"));
    }
    
    /**
     * Delete user - MISSING AUTHORIZATION
     */
    @DeleteMapping("/{userId}")
    public ResponseEntity<?> deleteUser(@PathVariable Long userId) {
        // ⚠️ Issue: No authentication/authorization check
        // Anyone can delete any user!
        
        if (!userRepository.existsById(userId)) {
            return ResponseEntity.notFound().build();
        }
        
        userRepository.deleteById(userId);
        
        // ⚠️ Issue: No audit logging
        return ResponseEntity.ok(Map.of("message", "User " + userId + " deleted"));
    }
    
    /**
     * Get all users - NO PAGINATION, RETURNS SENSITIVE DATA
     */
    @GetMapping
    public ResponseEntity<?> getAllUsers() {
        // ⚠️ Issue: No authorization check
        // ⚠️ Issue: No pagination - returns all records
        // ⚠️ Issue: Returns password hashes
        
        List<User> users = userRepository.findAll();
        return ResponseEntity.ok(users);
    }
    
    /**
     * Weak password hashing - DO NOT USE IN PRODUCTION
     */
    private String hashPasswordMD5(String password) {
        try {
            // ⚠️ Issue: MD5 is cryptographically broken
            // ⚠️ Issue: No salt used
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(password.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            // ⚠️ Issue: Returning plain password on error
            return password;
        }
    }
}
