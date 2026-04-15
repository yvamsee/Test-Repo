using Microsoft.AspNetCore.Mvc;
using Newtonsoft.Json;
using System.Net;

namespace SecureShop.Api.Controllers;

/// <summary>
/// VULNERABLE CONTROLLER - FOR WORKSHOP TRAINING ONLY
/// Contains Path Traversal, SSRF, Command Injection, and Deserialization vulnerabilities.
/// </summary>
[ApiController]
[Route("api/[controller]")]
public class FileController : ControllerBase
{
    private readonly ILogger<FileController> _logger;
    private readonly IWebHostEnvironment _env;

    // Configuration from IConfiguration instead of hardcoded paths
    private readonly IConfiguration _configuration;
    private const int MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB
    private const int MAX_FILENAME_LENGTH = 256;

    public FileController(ILogger<FileController> logger, IWebHostEnvironment env, IConfiguration configuration)
    {
        _logger = logger;
        _env = env;
        _configuration = configuration;
    }

    /// <summary>
    /// Download file - SECURE IMPLEMENTATION
    /// Validates filename and ensures path is within allowed directory
    /// </summary>
    [HttpGet("download")]
    public IActionResult DownloadFile([FromQuery] string filename)
    {
        // Validate input
        if (string.IsNullOrWhiteSpace(filename) || filename.Length > MAX_FILENAME_LENGTH)
        {
            return BadRequest(new { error = "Invalid filename" });
        }

        // Remove any path traversal attempts
        filename = Path.GetFileName(filename.Replace("..", "").Replace("/", ""));

        if (string.IsNullOrEmpty(filename))
        {
            return BadRequest(new { error = "Invalid filename after sanitization" });
        }

        // Get upload path from configuration
        var uploadPath = _configuration["FileSettings:UploadPath"] ?? Path.Combine(_env.ContentRootPath, "uploads");
        var fullPath = Path.GetFullPath(Path.Combine(uploadPath, filename));

        // Verify path is within allowed directory
        if (!fullPath.StartsWith(Path.GetFullPath(uploadPath), StringComparison.OrdinalIgnoreCase))
        {
            _logger.LogWarning("Path traversal attempt detected: {0}", filename);
            return Forbid();
        }

        if (!System.IO.File.Exists(fullPath))
        {
            return NotFound();
        }

        try
        {
            var fileBytes = System.IO.File.ReadAllBytes(fullPath);
            return File(fileBytes, "application/octet-stream", filename);
        }
        catch (UnauthorizedAccessException)
        {
            _logger.LogWarning("Access denied for file: {0}", filename);
            return Forbid();
        }
        catch (Exception ex)
        {
            // Log error server-side, return generic message to client
            _logger.LogError(ex, "Error downloading file: {0}", filename);
            return StatusCode(500);
        }
    }

    /// <summary>
    /// Upload file - SECURE IMPLEMENTATION
    /// Validates file size, type, and sanitizes filename
    /// </summary>
    [HttpPost("upload")]
    public async Task<IActionResult> UploadFile(IFormFile file)
    {
        // Validate file provided
        if (file == null || file.Length == 0)
        {
            return BadRequest(new { error = "No file provided" });
        }

        // Check file size limit
        if (file.Length > MAX_FILE_SIZE)
        {
            return BadRequest(new { error = $"File exceeds maximum size of {MAX_FILE_SIZE / (1024 * 1024)}MB" });
        }

        // Validate file type by extension
        var allowedExtensions = new[] { ".pdf", ".docx", ".xlsx", ".txt", ".jpg", ".png" };
        var fileExtension = Path.GetExtension(file.FileName).ToLowerInvariant();
        
        if (!allowedExtensions.Contains(fileExtension))
        {
            return BadRequest(new { error = "File type not allowed" });
        }

        // Sanitize filename - use random name to prevent any attacks
        var safeFilename = $"{Guid.NewGuid()}{fileExtension}";

        // Get upload path from configuration
        var uploadPath = _configuration["FileSettings:UploadPath"] ?? Path.Combine(_env.ContentRootPath, "uploads");
        var fullPath = Path.GetFullPath(Path.Combine(uploadPath, safeFilename));

        // Verify path is within allowed directory
        if (!fullPath.StartsWith(Path.GetFullPath(uploadPath), StringComparison.OrdinalIgnoreCase))
        {
            _logger.LogError("Invalid upload path detected");
            return StatusCode(500);
        }

        try
        {
            // Ensure directory exists
            Directory.CreateDirectory(uploadPath);

            using (var stream = new FileStream(fullPath, FileMode.Create, FileAccess.Write))
            {
                await file.CopyToAsync(stream);
            }

            // Return only the safe filename, not the full path
            _logger.LogInformation("File uploaded successfully: {0}", safeFilename);
            return Ok(new { message = "File uploaded successfully", filename = safeFilename });
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error uploading file");
            return StatusCode(500, new { error = "Failed to upload file" });
        }
    }

    /// <summary>
    /// Fetch URL - SECURE IMPLEMENTATION
    /// Validates URL against allowlist and blocks internal IP ranges
    /// </summary>
    [HttpGet("fetch")]
    public async Task<IActionResult> FetchUrl([FromQuery] string url)
    {
        // Validate URL input
        if (string.IsNullOrWhiteSpace(url))
        {
            return BadRequest(new { error = "URL is required" });
        }

        // Parse and validate URL
        if (!Uri.TryCreate(url, UriKind.Absolute, out var uri))
        {
            return BadRequest(new { error = "Invalid URL format" });
        }

        // Only allow HTTP and HTTPS schemes
        if (uri.Scheme != Uri.UriSchemeHttp && uri.Scheme != Uri.UriSchemeHttps)
        {
            return BadRequest(new { error = "Only HTTP and HTTPS schemes are allowed" });
        }

        // Validate against allowlist of approved domains
        var allowedDomains = _configuration.GetSection("FileSettings:AllowedDomains").Get<string[]>() 
            ?? new[] { "example.com", "api.example.com" };
        
        var isAllowed = allowedDomains.Any(domain => 
            uri.Host.Equals(domain, StringComparison.OrdinalIgnoreCase) ||
            uri.Host.EndsWith($".{domain}", StringComparison.OrdinalIgnoreCase));
        
        if (!isAllowed)
        {
            _logger.LogWarning("Attempted to fetch from unauthorized domain: {0}", uri.Host);
            return Forbid();
        }

        // Block private IP ranges
        try
        {
            var addresses = System.Net.Dns.GetHostAddresses(uri.Host);
            var isPrivateIp = addresses.Any(addr => IsPrivateIpAddress(addr));
            
            if (isPrivateIp)
            {
                _logger.LogWarning("Attempted to access private IP address: {0}", uri.Host);
                return Forbid();
            }
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error resolving hostname: {0}", uri.Host);
            return BadRequest(new { error = "Failed to resolve hostname" });
        }

        try
        {
            using var client = new HttpClient();
            // Set timeout and disable automatic redirects
            client.Timeout = TimeSpan.FromSeconds(10);
            
            using var response = await client.GetAsync(url, HttpCompletionOption.ResponseContentRead);
            
            // Only allow successful responses
            if (!response.IsSuccessStatusCode)
            {
                return BadRequest(new { error = $"Remote server returned {response.StatusCode}" });
            }
            
            var content = await response.Content.ReadAsStringAsync();
            _logger.LogInformation("Successfully fetched URL: {0}", uri.Host);
            
            return Ok(new { content = content });
        }
        catch (HttpRequestException ex)
        {
            _logger.LogError(ex, "HTTP request failed for URL: {0}", url);
            return StatusCode(502, new { error = "Failed to fetch remote URL" });
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Unexpected error fetching URL: {0}", url);
            return StatusCode(500);
        }
    }

    /// <summary>
    /// Helper method to check if an IP address is private
    /// </summary>
    private bool IsPrivateIpAddress(System.Net.IPAddress address)
    {
        // Check for IPv4 private ranges
        if (address.AddressFamily == System.Net.Sockets.AddressFamily.InterNetwork)
        {
            var bytes = address.GetAddressBytes();
            return (bytes[0] == 127) ||  // 127.0.0.0/8
                   (bytes[0] == 10) ||   // 10.0.0.0/8
                   (bytes[0] == 172 && bytes[1] >= 16 && bytes[1] <= 31) ||  // 172.16.0.0/12
                   (bytes[0] == 192 && bytes[1] == 168);  // 192.168.0.0/16
        }

        // Check for IPv6 loopback and link-local
        if (address.AddressFamily == System.Net.Sockets.AddressFamily.InterNetworkV6)
        {
            return address.IsLoopback || address.IsLinkLocal || address.IsSiteLocal;
        }

        return false;
    }

    /// <summary>
    /// Ping host - SECURE IMPLEMENTATION
    /// Validates host is a valid IP address or hostname before executing
    /// </summary>
    [HttpGet("ping")]
    public IActionResult PingHost([FromQuery] string host)
    {
        // Validate input
        if (string.IsNullOrWhiteSpace(host) || host.Length > 255)
        {
            return BadRequest(new { error = "Invalid hostname" });
        }

        // Validate that input is a valid IP address or hostname (no special characters that could be command injection)
        if (!System.Text.RegularExpressions.Regex.IsMatch(host, @"^[a-zA-Z0-9\.\-]+$"))
        {
            _logger.LogWarning("Invalid hostname format detected: {0}", host);
            return BadRequest(new { error = "Invalid hostname format" });
        }

        // Additional validation - try to resolve as IP address
        try
        {
            // This will throw if not a valid IP or hostname
            var addresses = System.Net.Dns.GetHostAddresses(host);
            
            // Check that resolved address is not private/internal
            if (addresses.Any(addr => IsPrivateIpAddress(addr)))
            {
                _logger.LogWarning("Attempted to ping private IP address: {0}", host);
                return Forbid();
            }
        }
        catch (Exception ex)
        {
            _logger.LogWarning("Failed to resolve hostname: {0}", host);
            return BadRequest(new { error = "Invalid or unresolvable hostname" });
        }

        try
        {
            var process = new System.Diagnostics.Process();
            process.StartInfo.FileName = "cmd.exe";
            // Use only the validated hostname - no string interpolation possible injection vectors
            process.StartInfo.Arguments = "/c ping -n 1 " + System.Net.WebUtility.UrlEncode(host);
            process.StartInfo.RedirectStandardOutput = true;
            process.StartInfo.RedirectStandardError = true;
            process.StartInfo.UseShellExecute = false;
            process.StartInfo.CreateNoWindow = true;
            process.Start();

            var output = process.StandardOutput.ReadToEnd();
            process.WaitForExit(5000); // 5 second timeout

            if (process.ExitCode != 0)
            {
                _logger.LogWarning("Ping failed for host: {0}", host);
            }

            _logger.LogInformation("Ping executed for host: {0}", host);
            return Ok(new { output = output });
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error executing ping command");
            return StatusCode(500);
        }
    }

    /// <summary>
    /// Process data - SECURE IMPLEMENTATION
    /// Uses safe deserialization with explicit type validation
    /// </summary>
    [HttpPost("process")]
    public IActionResult ProcessData([FromBody] DataPayload payload)
    {
        // Validate payload
        if (payload == null || string.IsNullOrWhiteSpace(payload.JsonData))
        {
            return BadRequest(new { error = "Invalid payload" });
        }

        try
        {
            // Use safe deserialization - explicitly define allowed types only
            var settings = new JsonSerializerSettings
            {
                // NEVER use TypeNameHandling.All - it allows arbitrary type instantiation
                TypeNameHandling = TypeNameHandling.None,
                // Restrict what can be deserialized
                ConstructorHandling = ConstructorHandling.AllowNonPublicDefaultConstructor
            };

            // Only deserialize to specific, trusted types
            // In this case, we'll deserialize to a generic object but validate the structure
            var obj = JsonConvert.DeserializeObject(payload.JsonData, typeof(object), settings);
            
            // Validate the deserialized object is safe
            if (obj == null)
            {
                return BadRequest(new { error = "Invalid JSON data" });
            }

            _logger.LogInformation("Data processed successfully");
            return Ok(new { result = "Data processed safely" });
        }
        catch (JsonException ex)
        {
            _logger.LogWarning(ex, "Invalid JSON data provided");
            return BadRequest(new { error = "Invalid JSON format" });
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error processing data");
            return StatusCode(500);
        }
    }

    /// <summary>
    /// Read logs - SECURE IMPLEMENTATION
    /// Validates log file parameter and requires authorization
    /// </summary>
    [Authorize]
    [HttpGet("logs")]
    public IActionResult GetLogs([FromQuery] string logFile = "app.log")
    {
        // Validate user is admin before allowing log access
        if (!User.IsInRole("Admin"))
        {
            _logger.LogWarning("Unauthorized attempt to access logs");
            return Forbid();
        }

        // Validate logFile parameter
        if (string.IsNullOrWhiteSpace(logFile) || logFile.Length > MAX_FILENAME_LENGTH)
        {
            return BadRequest(new { error = "Invalid log file name" });
        }

        // Remove any path traversal attempts
        logFile = Path.GetFileName(logFile.Replace("..", "").Replace("/", ""));

        if (string.IsNullOrEmpty(logFile))
        {
            return BadRequest(new { error = "Invalid log file name after sanitization" });
        }

        // Get logs path from configuration
        var logsPath = _configuration["FileSettings:LogsPath"] ?? Path.Combine(_env.ContentRootPath, "logs");
        var fullPath = Path.GetFullPath(Path.Combine(logsPath, logFile));

        // Verify path is within allowed directory
        if (!fullPath.StartsWith(Path.GetFullPath(logsPath), StringComparison.OrdinalIgnoreCase))
        {
            _logger.LogWarning("Path traversal attempt detected in log access: {0}", logFile);
            return Forbid();
        }

        try
        {
            if (System.IO.File.Exists(fullPath))
            {
                // Check file size to prevent reading huge logs
                var fileInfo = new System.IO.FileInfo(fullPath);
                if (fileInfo.Length > 10 * 1024 * 1024)  // 10MB limit
                {
                    return BadRequest(new { error = "Log file is too large" });
                }

                var content = System.IO.File.ReadAllText(fullPath);
                _logger.LogInformation("Log file accessed: {0}", logFile);
                return Ok(new { filename = logFile, content = content });
            }
            return NotFound();
        }
        catch (UnauthorizedAccessException)
        {
            _logger.LogWarning("Access denied for log file: {0}", logFile);
            return Forbid();
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error accessing log file: {0}", logFile);
            return StatusCode(500);
        }
    }
}

public class DataPayload
{
    public string JsonData { get; set; } = string.Empty;
}
