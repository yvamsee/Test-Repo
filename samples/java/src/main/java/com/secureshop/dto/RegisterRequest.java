package com.secureshop.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * Registration request DTO
 */
public class RegisterRequest {
    
    @Size(max = 50)
    private String username;
    
    // ⚠️ Issue: Very weak password validation
    @Size(min = 4, message = "Password must be at least 4 characters")
    private String password;
    
    @Email
    private String email;
    
    public RegisterRequest() {}
    
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
