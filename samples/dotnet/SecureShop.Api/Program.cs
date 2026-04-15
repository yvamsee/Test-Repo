using Microsoft.EntityFrameworkCore;
using SecureShop.Api.Data;

var builder = WebApplication.CreateBuilder(args);

// Add services to the container.
builder.Services.AddControllers();
builder.Services.AddEndpointsApiExplorer();
builder.Services.AddSwaggerGen(c =>
{
    c.SwaggerDoc("v1", new() { Title = "SecureShop API", Version = "v1" });
});

// ⚠️ Issue: Using In-Memory database for demo purposes
// In production, this would connect to a real SQL Server
builder.Services.AddDbContext<SecureShopDbContext>(options =>
    options.UseInMemoryDatabase("SecureShopDb"));

// Add session support
builder.Services.AddDistributedMemoryCache();
builder.Services.AddSession(options =>
{
    options.IdleTimeout = TimeSpan.FromMinutes(30);
    options.Cookie.HttpOnly = true;
    options.Cookie.IsEssential = true;
});

var app = builder.Build();

// Seed the database
using (var scope = app.Services.CreateScope())
{
    var context = scope.ServiceProvider.GetRequiredService<SecureShopDbContext>();
    DbInitializer.Initialize(context);
}

// Configure the HTTP request pipeline.
if (app.Environment.IsDevelopment())
{
    app.UseSwagger();
    app.UseSwaggerUI();
}

// ⚠️ Issue: HTTPS redirection commented out for demo
// app.UseHttpsRedirection();

app.UseSession();
app.UseAuthorization();
app.MapControllers();

Console.WriteLine("===========================================");
Console.WriteLine("  SecureShop API - VULNERABLE DEMO APP");
Console.WriteLine("  FOR WORKSHOP TRAINING ONLY!");
Console.WriteLine("===========================================");
Console.WriteLine("");
Console.WriteLine("Swagger UI: http://localhost:5000/swagger");
Console.WriteLine("");
Console.WriteLine("Test the agents:");
Console.WriteLine("  @code-review Review the UserController");
Console.WriteLine("  @security-review Scan for vulnerabilities");
Console.WriteLine("");

app.Run("http://localhost:5000");
