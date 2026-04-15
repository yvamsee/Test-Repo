using System.ComponentModel.DataAnnotations;

namespace SecureShop.Api.Models.DTOs;

/// <summary>
/// Login request DTO
/// </summary>
public class LoginRequest
{
    // ⚠️ Issue: No validation attributes
    public string Username { get; set; } = string.Empty;
    public string Password { get; set; } = string.Empty;
}

/// <summary>
/// Registration request DTO
/// </summary>
public class RegisterRequest
{
    // ⚠️ Issue: Weak validation
    [StringLength(50)]
    public string Username { get; set; } = string.Empty;
    
    // ⚠️ Issue: No password strength validation
    [MinLength(4)]  // Very weak!
    public string Password { get; set; } = string.Empty;
    
    [EmailAddress]
    public string Email { get; set; } = string.Empty;
}

/// <summary>
/// Update profile request DTO
/// </summary>
public class UpdateProfileRequest
{
    public string Username { get; set; } = string.Empty;
    public string Email { get; set; } = string.Empty;
    
    // ⚠️ Issue: Allowing role to be set by user (privilege escalation)
    public string Role { get; set; } = string.Empty;
}

/// <summary>
/// Order request DTO
/// </summary>
public class OrderRequest
{
    public string OrderId { get; set; } = string.Empty;
    public string CustomerId { get; set; } = string.Empty;
    public string ProductId { get; set; } = string.Empty;
    public int Quantity { get; set; }
    public string ShippingAddress { get; set; } = string.Empty;
    public string PaymentMethod { get; set; } = string.Empty;
}

/// <summary>
/// API response wrapper
/// </summary>
public class ApiResponse<T>
{
    public bool Success { get; set; }
    public string Message { get; set; } = string.Empty;
    public T? Data { get; set; }
    
    // ⚠️ Issue: Including technical details in response
    public string? StackTrace { get; set; }
}

/// <summary>
/// File download request
/// </summary>
public class FileRequest
{
    // ⚠️ Issue: No validation for path traversal
    public string Filename { get; set; } = string.Empty;
}
