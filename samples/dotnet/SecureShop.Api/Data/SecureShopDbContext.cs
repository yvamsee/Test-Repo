using Microsoft.EntityFrameworkCore;
using SecureShop.Api.Models;

namespace SecureShop.Api.Data;

public class SecureShopDbContext : DbContext
{
    public SecureShopDbContext(DbContextOptions<SecureShopDbContext> options) 
        : base(options)
    {
    }

    public DbSet<User> Users { get; set; }
    public DbSet<Product> Products { get; set; }
    public DbSet<Order> Orders { get; set; }
    public DbSet<AuditLog> AuditLogs { get; set; }

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        base.OnModelCreating(modelBuilder);

        modelBuilder.Entity<User>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.Username).IsRequired().HasMaxLength(50);
            entity.Property(e => e.Email).IsRequired().HasMaxLength(100);
            entity.Property(e => e.Password).IsRequired();
        });

        modelBuilder.Entity<Product>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.Name).IsRequired().HasMaxLength(100);
            entity.Property(e => e.Price).HasPrecision(18, 2);
        });

        modelBuilder.Entity<Order>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.TotalAmount).HasPrecision(18, 2);
        });
    }
}

/// <summary>
/// Database initializer with seed data
/// </summary>
public static class DbInitializer
{
    public static void Initialize(SecureShopDbContext context)
    {
        context.Database.EnsureCreated();

        // Seed Users
        if (!context.Users.Any())
        {
            var users = new List<User>
            {
                new User 
                { 
                    Username = "admin", 
                    Email = "admin@secureshop.com",
                    // ⚠️ Issue: Plain text password in seed data
                    Password = "admin123",
                    Role = "Admin"
                },
                new User 
                { 
                    Username = "john_doe", 
                    Email = "john@example.com",
                    Password = "password123",
                    Role = "User"
                },
                new User 
                { 
                    Username = "jane_smith", 
                    Email = "jane@example.com",
                    Password = "jane2024",
                    Role = "User"
                }
            };

            context.Users.AddRange(users);
        }

        // Seed Products
        if (!context.Products.Any())
        {
            var products = new List<Product>
            {
                new Product 
                { 
                    Name = "Laptop Pro 15", 
                    Description = "High-performance laptop",
                    Price = 1299.99m,
                    StockQuantity = 50,
                    Category = "Electronics"
                },
                new Product 
                { 
                    Name = "Wireless Mouse", 
                    Description = "Ergonomic wireless mouse",
                    Price = 29.99m,
                    StockQuantity = 200,
                    Category = "Accessories"
                },
                new Product 
                { 
                    Name = "USB-C Hub", 
                    Description = "7-in-1 USB-C hub",
                    Price = 49.99m,
                    StockQuantity = 150,
                    Category = "Accessories"
                }
            };

            context.Products.AddRange(products);
        }

        context.SaveChanges();
    }
}
