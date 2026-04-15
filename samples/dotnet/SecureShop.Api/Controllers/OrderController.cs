using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using SecureShop.Api.Data;
using SecureShop.Api.Models;
using SecureShop.Api.Models.DTOs;

namespace SecureShop.Api.Controllers;

/// <summary>
/// VULNERABLE CONTROLLER - FOR WORKSHOP TRAINING ONLY
/// Contains intentional security vulnerabilities and code quality issues.
/// </summary>
[ApiController]
[Route("api/[controller]")]
public class OrderController : ControllerBase
{
    private readonly SecureShopDbContext _context;
    private readonly ILogger<OrderController> _logger;

    public OrderController(SecureShopDbContext context, ILogger<OrderController> logger)
    {
        _context = context;
        _logger = logger;
    }

    /// <summary>
    /// Process order - TOO MANY RESPONSIBILITIES, MAGIC NUMBERS
    /// </summary>
    [HttpPost]
    public async Task<IActionResult> ProcessOrder([FromBody] OrderRequest request)
    {
        // ⚠️ Issue: No input validation
        // ⚠️ Issue: Method doing too many things (violates SRP)
        
        try
        {
            // Get product price
            var productId = int.Parse(request.ProductId);
            var product = await _context.Products.FindAsync(productId);
            
            if (product == null)
            {
                return NotFound(new { error = "Product not found" });
            }

            var price = product.Price;
            var quantity = request.Quantity;

            // ⚠️ Issue: Magic numbers
            decimal discount = 0;
            if (quantity > 10) discount = 0.1m;
            if (quantity > 50) discount = 0.2m;
            if (quantity > 100) discount = 0.3m;

            // ⚠️ Issue: More magic numbers
            decimal shipping = 9.99m;
            decimal taxRate = 0.08m;

            // Calculate totals
            var subtotal = price * quantity;
            var discountAmount = subtotal * discount;
            var taxAmount = (subtotal - discountAmount) * taxRate;
            var total = subtotal - discountAmount + taxAmount + shipping;

            // ⚠️ Issue: No transaction handling
            var order = new Order
            {
                OrderNumber = Guid.NewGuid().ToString(),
                CustomerId = int.Parse(request.CustomerId),
                ProductId = productId,
                Quantity = quantity,
                TotalAmount = total,
                ShippingAddress = request.ShippingAddress,
                Status = "Pending"
            };

            _context.Orders.Add(order);
            await _context.SaveChangesAsync();

            // ⚠️ Issue: Swallowed exception
            try
            {
                // Simulate sending email
                // SendConfirmationEmail(order);
            }
            catch
            {
                // Silently ignore email failures
            }

            return Ok(new 
            { 
                success = true, 
                orderId = order.OrderNumber,
                total = total
            });
        }
        catch (FormatException)
        {
            return BadRequest(new { error = "Invalid ID format" });
        }
        catch (Exception ex)
        {
            // ⚠️ Issue: Exposing internal errors
            return StatusCode(500, new { error = ex.Message, stack = ex.StackTrace });
        }
    }

    /// <summary>
    /// Get orders - NO PAGINATION, NO AUTHORIZATION
    /// </summary>
    [HttpGet]
    public async Task<IActionResult> GetAllOrders()
    {
        // ⚠️ Issue: No authorization check
        // ⚠️ Issue: No pagination - returns all records
        // ⚠️ Issue: Could cause memory issues with large datasets
        
        var orders = await _context.Orders.ToListAsync();
        return Ok(orders);
    }

    /// <summary>
    /// Get order by customer - IDOR vulnerability
    /// </summary>
    [HttpGet("customer/{customerId}")]
    public async Task<IActionResult> GetCustomerOrders(int customerId)
    {
        // ⚠️ Issue: IDOR - Insecure Direct Object Reference
        // Any user can view any other user's orders by changing the ID
        // No check if the current user has permission to view these orders
        
        var orders = await _context.Orders
            .Where(o => o.CustomerId == customerId)
            .ToListAsync();

        return Ok(orders);
    }

    /// <summary>
    /// Cancel order - MISSING BUSINESS LOGIC VALIDATION
    /// </summary>
    [HttpDelete("{orderId}")]
    public async Task<IActionResult> CancelOrder(string orderId)
    {
        // ⚠️ Issue: No authorization check
        // ⚠️ Issue: No business rules (can cancel shipped orders?)
        
        var order = await _context.Orders
            .FirstOrDefaultAsync(o => o.OrderNumber == orderId);

        if (order == null)
        {
            return NotFound();
        }

        // ⚠️ Issue: Hard delete instead of soft delete
        _context.Orders.Remove(order);
        await _context.SaveChangesAsync();

        return Ok(new { message = "Order cancelled" });
    }
}
