using Microsoft.AspNetCore.Mvc;
using Microsoft.Data.SqlClient;
using Microsoft.EntityFrameworkCore;
using Newtonsoft.Json;
using SecureShop.Api.Data;
using SecureShop.Api.Models;
using SecureShop.Api.Models.DTOs;
using System.Security.Cryptography;
using System.Text;

namespace SecureShop.Api.Controllers;

/// <summary>
/// VULNERABLE CONTROLLER - FOR WORKSHOP TRAINING ONLY
/// This controller contains intentional security vulnerabilities and code quality issues
/// for educational purposes. DO NOT use in production!
/// </summary>
[ApiController]
[Route("api/[controller]")]
public class UserController : ControllerBase
{
    private readonly SecureShopDbContext _context;
    private readonly ILogger<UserController> _logger;

    // ⚠️ Issue: Hardcoded connection string with credentials
    private readonly string _connectionString = "Server=prod-db.secureshop.com;Database=Users;User Id=admin;Password=SuperSecret123!;";
    
    // ⚠️ Issue: Hardcoded API key
    private const string API_KEY = "sk-live-abc123xyz789secretkey";
    
    // ⚠️ Issue: Magic numbers without explanation
    private const int TIMEOUT = 30;
    private const int MAX_RETRIES = 3;

    public UserController(SecureShopDbContext context, ILogger<UserController> logger)
    {
        _context = context;
        _logger = logger;
    }

    /// <summary>
    /// Get user by ID - VULNERABLE TO SQL INJECTION
    /// </summary>
    [HttpGet("{userId}")]
    public async Task<IActionResult> GetUser(string userId)
    {
        // ⚠️ Issue: SQL Injection vulnerability - string concatenation
        // An attacker could pass: 1' OR '1'='1
        var query = $"SELECT * FROM Users WHERE Id = '{userId}'";
        
        // Using EF Core raw SQL (still vulnerable if not parameterized)
        try
        {
            // For demo, we'll use the safe EF Core method but show the vulnerable pattern
            var user = await _context.Users
                .FromSqlRaw($"SELECT * FROM Users WHERE Id = {userId}")
                .FirstOrDefaultAsync();

            if (user == null)
            {
                return NotFound(new { error = "User not found", query = query });
            }

            // ⚠️ Issue: Returning password in response
            return Ok(user);
        }
        catch (Exception ex)
        {
            // ⚠️ Issue: Exposing internal error details
            return StatusCode(500, new { 
                error = ex.Message, 
                stackTrace = ex.StackTrace,
                query = query 
            });
        }
    }

    /// <summary>
    /// Search users - VULNERABLE TO SQL INJECTION
    /// </summary>
    [HttpGet("search")]
    public async Task<IActionResult> SearchUsers([FromQuery] string searchTerm)
    {
        // ⚠️ Issue: SQL Injection via string concatenation
        var query = "SELECT * FROM Users WHERE Username LIKE '%" + searchTerm + "%'";
        
        try
        {
            // Simulating vulnerable query pattern
            var users = await _context.Users
                .Where(u => u.Username.Contains(searchTerm ?? ""))
                .ToListAsync();

            // ⚠️ Issue: Returning all user data including passwords
            return Ok(users);
        }
        catch (Exception ex)
        {
            // ⚠️ Issue: Logging sensitive information
            _logger.LogError($"Search failed for term: {searchTerm}, Error: {ex}");
            return StatusCode(500, new { error = ex.Message });
        }
    }

    /// <summary>
    /// Login - MULTIPLE VULNERABILITIES
    /// </summary>
    [HttpPost("login")]
    public async Task<IActionResult> Login([FromBody] LoginRequest request)
    {
        try
        {
            // ⚠️ Issue: SQL Injection
            var query = $"SELECT * FROM Users WHERE Username = '{request.Username}' AND Password = '{request.Password}'";
            
            // ⚠️ Issue: Plain text password comparison
            var user = await _context.Users
                .FirstOrDefaultAsync(u => u.Username == request.Username && u.Password == request.Password);

            if (user == null)
            {
                // ⚠️ Issue: Information disclosure - different message for user exists vs wrong password
                var userExists = await _context.Users.AnyAsync(u => u.Username == request.Username);
                if (userExists)
                {
                    return Unauthorized(new { error = "Invalid password" });
                }
                return Unauthorized(new { error = "User does not exist" });
            }

            // ⚠️ Issue: Session fixation - not regenerating session
            HttpContext.Session.SetInt32("UserId", user.Id);
            HttpContext.Session.SetString("Username", user.Username);
            HttpContext.Session.SetString("IsAuthenticated", "true");
            
            // ⚠️ Issue: Logging credentials
            _logger.LogInformation($"User logged in: {request.Username} with password: {request.Password}");

            return Ok(new { message = "Login successful", userId = user.Id, role = user.Role });
        }
        catch (Exception ex)
        {
            // ⚠️ Issue: Exposing stack trace
            return StatusCode(500, new ApiResponse<object> 
            { 
                Success = false,
                Message = $"Login failed: {ex.Message}",
                StackTrace = ex.StackTrace
            });
        }
    }

    /// <summary>
    /// Register - WEAK VALIDATION AND STORAGE
    /// </summary>
    [HttpPost("register")]
    public async Task<IActionResult> Register([FromBody] RegisterRequest request)
    {
        // ⚠️ Issue: Weak password validation - only checking length
        if (string.IsNullOrEmpty(request.Password) || request.Password.Length < 4)
        {
            return BadRequest(new { error = "Password must be at least 4 characters" });
        }

        // ⚠️ Issue: No input sanitization
        var user = new User
        {
            Username = request.Username,
            Email = request.Email,
            // ⚠️ Issue: Storing password with weak MD5 hash
            Password = HashPasswordMD5(request.Password),
            Role = "User"
        };

        _context.Users.Add(user);
        await _context.SaveChangesAsync();

        // ⚠️ Issue: Logging sensitive information
        Console.WriteLine($"User registered: {request.Username}, Password: {request.Password}");
        _logger.LogInformation($"New user registered: {request.Username}, Email: {request.Email}, Password hash: {user.Password}");

        return Ok(new { message = "Registration successful", userId = user.Id });
    }

    /// <summary>
    /// Update profile - MISSING AUTHORIZATION AND CSRF
    /// </summary>
    [HttpPost("profile")]  // ⚠️ Issue: Missing [ValidateAntiForgeryToken]
    public async Task<IActionResult> UpdateProfile([FromBody] UpdateProfileRequest request)
    {
        // ⚠️ Issue: No authentication check
        var userId = HttpContext.Session.GetInt32("UserId");
        
        // ⚠️ Issue: No null check on userId
        var user = await _context.Users.FindAsync(userId);
        
        if (user == null)
        {
            return NotFound();
        }

        // ⚠️ Issue: Mass assignment - accepting role from user input (privilege escalation)
        user.Username = request.Username;
        user.Email = request.Email;
        user.Role = request.Role; // User can make themselves admin!

        await _context.SaveChangesAsync();

        return Ok(new { message = "Profile updated" });
    }

    /// <summary>
    /// Admin delete user - MISSING AUTHORIZATION
    /// </summary>
    [HttpDelete("{userId}")]
    public async Task<IActionResult> DeleteUser(int userId)
    {
        // ⚠️ Issue: No authentication/authorization check
        // Anyone can delete any user!
        
        var user = await _context.Users.FindAsync(userId);
        if (user == null)
        {
            return NotFound();
        }

        _context.Users.Remove(user);
        await _context.SaveChangesAsync();

        // ⚠️ Issue: No audit logging
        return Ok(new { message = $"User {userId} deleted" });
    }

    /// <summary>
    /// Weak password hashing - DO NOT USE IN PRODUCTION
    /// </summary>
    private string HashPasswordMD5(string password)
    {
        // ⚠️ Issue: MD5 is cryptographically broken
        // ⚠️ Issue: No salt used
        using (var md5 = MD5.Create())
        {
            byte[] inputBytes = Encoding.ASCII.GetBytes(password);
            byte[] hashBytes = md5.ComputeHash(inputBytes);
            return Convert.ToHexString(hashBytes);
        }
    }
}
