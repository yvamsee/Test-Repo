package com.secureshop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * SecureShop API - VULNERABLE DEMO APPLICATION
 * FOR WORKSHOP TRAINING ONLY - DO NOT USE IN PRODUCTION!
 * 
 * This application contains intentional security vulnerabilities
 * for educational purposes.
 */
@SpringBootApplication
public class SecureShopApplication {

    public static void main(String[] args) {
        System.out.println("===========================================");
        System.out.println("  SecureShop API - VULNERABLE DEMO APP");
        System.out.println("  FOR WORKSHOP TRAINING ONLY!");
        System.out.println("===========================================");
        System.out.println();
        System.out.println("Swagger UI: http://localhost:8080/swagger-ui.html");
        System.out.println("H2 Console: http://localhost:8080/h2-console");
        System.out.println();
        System.out.println("Test the agents:");
        System.out.println("  @code-review Review the UserController");
        System.out.println("  @security-review Scan for vulnerabilities");
        System.out.println();
        
        SpringApplication.run(SecureShopApplication.class, args);
    }
}
