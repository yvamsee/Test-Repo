using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using SecureShop.Api.Data;

namespace SecureShop.Api.Controllers;

/// <summary>
/// VULNERABLE CONTROLLER - FOR WORKSHOP TRAINING ONLY
/// Contains additional vulnerabilities for demonstration.
/// </summary>
[ApiController]
[Route("api/[controller]")]
public class ProductController : ControllerBase
{
    private readonly SecureShopDbContext _context;

    // ⚠️ Issue: Global mutable state
    private static Dictionary<string, object> _cache = new();
    
    // ⚠️ Issue: Magic numbers
    private const int PAGE_SIZE = 100;

    public ProductController(SecureShopDbContext context)
    {
        _context = context;
    }

    /// <summary>
    /// Get all products - NO PAGINATION ISSUE
    /// </summary>
    [HttpGet]
    public async Task<IActionResult> GetProducts()
    {
        // ⚠️ Issue: No pagination - memory issues with large datasets
        var products = await _context.Products.ToListAsync();
        return Ok(products);
    }

    /// <summary>
    /// Search products - POTENTIAL ReDoS
    /// </summary>
    [HttpGet("search")]
    public async Task<IActionResult> SearchProducts([FromQuery] string query)
    {
        // ⚠️ Issue: No input validation
        // ⚠️ Issue: SQL-like patterns could cause issues
        
        if (string.IsNullOrWhiteSpace(query))
        {
            return BadRequest(new { error = "Query required" });
        }

        // ⚠️ Issue: Case-sensitive search, inefficient
        var products = await _context.Products
            .Where(p => p.Name.Contains(query) || p.Description.Contains(query))
            .ToListAsync();

        return Ok(products);
    }

    /// <summary>
    /// Get product - VERBOSE ERRORS
    /// </summary>
    [HttpGet("{id}")]
    public async Task<IActionResult> GetProduct(string id)
    {
        // ⚠️ Issue: No input validation
        try
        {
            var productId = int.Parse(id);
            var product = await _context.Products.FindAsync(productId);

            if (product == null)
            {
                // ⚠️ Issue: Information disclosure
                return NotFound(new { 
                    error = "Product not found", 
                    searchedId = id,
                    database = "SecureShopDb",
                    table = "Products"
                });
            }

            return Ok(product);
        }
        catch (FormatException ex)
        {
            // ⚠️ Issue: Exposing parsing error details
            return BadRequest(new { 
                error = "Invalid product ID format",
                provided = id,
                exception = ex.Message
            });
        }
    }

    /// <summary>
    /// Calculate discount - BUSINESS LOGIC VULNERABILITY
    /// </summary>
    [HttpPost("calculate-discount")]
    public IActionResult CalculateDiscount([FromBody] DiscountRequest request)
    {
        // ⚠️ Issue: No validation on negative quantities
        // Attacker could pass negative quantity for refund fraud
        
        var quantity = request.Quantity;
        var price = request.Price;

        // ⚠️ Issue: Magic numbers
        decimal discount = 0;
        if (quantity > 10) discount = 0.1m;
        if (quantity > 50) discount = 0.2m;
        if (quantity > 100) discount = 0.3m;
        
        // ⚠️ Issue: No maximum discount cap
        // ⚠️ Issue: Negative quantity could result in negative total
        var total = price * quantity * (1 - discount);

        // ⚠️ Issue: Floating point for currency
        return Ok(new { 
            subtotal = price * quantity,
            discount = discount * 100 + "%",
            total = total
        });
    }

    /// <summary>
    /// Update inventory - RACE CONDITION
    /// </summary>
    [HttpPost("{id}/inventory")]
    public async Task<IActionResult> UpdateInventory(int id, [FromBody] InventoryUpdate update)
    {
        // ⚠️ Issue: Race condition - no locking mechanism
        // Two concurrent requests could oversell
        
        var product = await _context.Products.FindAsync(id);
        if (product == null)
        {
            return NotFound();
        }

        // ⚠️ Issue: No validation that quantity doesn't go negative
        product.StockQuantity += update.QuantityChange;

        await _context.SaveChangesAsync();

        return Ok(new { newQuantity = product.StockQuantity });
    }
}

public class DiscountRequest
{
    public int Quantity { get; set; }
    public decimal Price { get; set; }
}

public class InventoryUpdate
{
    public int QuantityChange { get; set; }
}
