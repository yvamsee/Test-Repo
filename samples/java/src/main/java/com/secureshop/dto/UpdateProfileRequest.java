package com.secureshop.dto;

/**
 * Update profile request DTO
 */
public class UpdateProfileRequest {
    
    private String username;
    private String email;
    
    // ⚠️ Issue: Allowing role to be set by user (privilege escalation)
    private String role;
    
    public UpdateProfileRequest() {}
    
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
}
