package com.secureshop.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * VULNERABLE CONTROLLER - FOR WORKSHOP TRAINING ONLY
 * Contains Path Traversal, SSRF, Command Injection, XXE, and Deserialization vulnerabilities.
 */
@RestController
@RequestMapping("/api/files")
public class FileController {
    
    private static final Logger logger = LoggerFactory.getLogger(FileController.class);
    
    // ⚠️ Issue: Hardcoded paths
    private static final String UPLOAD_PATH = "C:/uploads";
    private static final String LOG_PATH = "C:/logs";
    
    /**
     * Download file - PATH TRAVERSAL VULNERABILITY
     */
    @GetMapping("/download")
    public ResponseEntity<?> downloadFile(@RequestParam String filename) {
        // ⚠️ Issue: Path traversal vulnerability
        // Attacker can access: ?filename=../../../etc/passwd
        // Or on Windows: ?filename=..\..\..\..\windows\system32\config\sam
        
        // ⚠️ Issue: No validation of filename
        Path filePath = Paths.get(UPLOAD_PATH, filename);
        
        try {
            if (!Files.exists(filePath)) {
                // ⚠️ Issue: Information disclosure
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                        "error", "File not found",
                        "path", filePath.toString()
                    ));
            }
            
            byte[] fileContent = Files.readAllBytes(filePath);
            return ResponseEntity.ok(fileContent);
            
        } catch (IOException ex) {
            // ⚠️ Issue: Exposing file system details
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(
                    "error", ex.getMessage(),
                    "path", filePath.toString(),
                    "stackTrace", Arrays.toString(ex.getStackTrace())
                ));
        }
    }
    
    /**
     * Upload file - MISSING VALIDATION
     */
    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(@RequestParam("file") MultipartFile file) {
        // ⚠️ Issue: No file type validation
        // ⚠️ Issue: No file size limit check
        // ⚠️ Issue: No malware scanning
        
        if (file.isEmpty()) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "No file provided"));
        }
        
        try {
            // ⚠️ Issue: Using original filename directly (could contain malicious paths)
            Path uploadPath = Paths.get(UPLOAD_PATH);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            
            // ⚠️ Issue: Path traversal via filename
            Path filePath = uploadPath.resolve(file.getOriginalFilename());
            Files.write(filePath, file.getBytes());
            
            // ⚠️ Issue: Returning internal path information
            return ResponseEntity.ok(Map.of(
                "message", "File uploaded",
                "path", filePath.toString(),
                "size", file.getSize()
            ));
            
        } catch (IOException ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", ex.getMessage()));
        }
    }
    
    /**
     * Fetch URL - SSRF VULNERABILITY
     */
    @GetMapping("/fetch")
    public ResponseEntity<?> fetchUrl(@RequestParam String url) {
        // ⚠️ Issue: SSRF - Server-Side Request Forgery
        // Attacker can access internal resources:
        // ?url=http://localhost:8080/api/admin
        // ?url=http://169.254.169.254/latest/meta-data/ (AWS metadata)
        // ?url=file:///etc/passwd
        
        // ⚠️ Issue: No URL validation
        // ⚠️ Issue: No allowlist for domains
        // ⚠️ Issue: No check for internal IPs
        
        try {
            URL targetUrl = new URL(url);
            HttpURLConnection connection = (HttpURLConnection) targetUrl.openConnection();
            connection.setRequestMethod("GET");
            
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(connection.getInputStream())
            );
            
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();
            
            return ResponseEntity.ok(Map.of("content", response.toString()));
            
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", ex.getMessage(), "url", url));
        }
    }
    
    /**
     * Execute command - COMMAND INJECTION
     */
    @GetMapping("/ping")
    public ResponseEntity<?> pingHost(@RequestParam String host) {
        // ⚠️ Issue: Command injection vulnerability
        // Attacker input: ?host=localhost;cat /etc/passwd
        // Or: ?host=localhost && dir c:\
        
        try {
            // ⚠️ Issue: User input directly in command
            String command = "ping -c 1 " + host;
            
            // On Windows
            if (System.getProperty("os.name").toLowerCase().contains("win")) {
                command = "ping -n 1 " + host;
            }
            
            Process process = Runtime.getRuntime().exec(command);
            
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream())
            );
            
            StringBuilder output = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
            
            return ResponseEntity.ok(Map.of("output", output.toString()));
            
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", ex.getMessage()));
        }
    }
    
    /**
     * Read logs - PATH TRAVERSAL + INFO DISCLOSURE
     */
    @GetMapping("/logs")
    public ResponseEntity<?> getLogs(@RequestParam(defaultValue = "app.log") String logFile) {
        // ⚠️ Issue: Path traversal
        Path logPath = Paths.get(LOG_PATH, logFile);
        
        // ⚠️ Issue: No authorization check for sensitive logs
        // ⚠️ Issue: No validation of logFile parameter
        
        try {
            if (Files.exists(logPath)) {
                String content = new String(Files.readAllBytes(logPath));
                return ResponseEntity.ok(Map.of("content", content));
            }
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "Log file not found", "path", logPath.toString()));
                
        } catch (IOException ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", ex.getMessage(), "path", logPath.toString()));
        }
    }
    
    /**
     * Parse XML - XXE VULNERABILITY
     */
    @PostMapping("/parse-xml")
    public ResponseEntity<?> parseXml(@RequestBody String xmlData) {
        // ⚠️ Issue: XXE (XML External Entity) vulnerability
        // Attacker can read local files or cause denial of service
        
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            // ⚠️ Issue: External entities not disabled!
            // factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            // factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            
            DocumentBuilder builder = factory.newDocumentBuilder();
            org.w3c.dom.Document document = builder.parse(new ByteArrayInputStream(xmlData.getBytes()));
            
            return ResponseEntity.ok(Map.of(
                "message", "XML parsed successfully",
                "rootElement", document.getDocumentElement().getNodeName()
            ));
            
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", ex.getMessage()));
        }
    }
    
    /**
     * Deserialize data - INSECURE DESERIALIZATION
     */
    @PostMapping("/deserialize")
    public ResponseEntity<?> deserializeData(@RequestBody byte[] data) {
        // ⚠️ Issue: Insecure deserialization
        // Deserializing untrusted data can lead to remote code execution
        
        try {
            ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(data));
            // ⚠️ Issue: Deserializing arbitrary objects
            Object obj = ois.readObject();
            ois.close();
            
            return ResponseEntity.ok(Map.of(
                "message", "Deserialized successfully",
                "type", obj.getClass().getName()
            ));
            
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", ex.getMessage()));
        }
    }
    
    /**
     * Execute system command - ANOTHER COMMAND INJECTION
     */
    @PostMapping("/execute")
    public ResponseEntity<?> executeCommand(@RequestBody Map<String, String> request) {
        // ⚠️ Issue: Direct command execution from user input
        String command = request.get("command");
        
        if (command == null || command.isEmpty()) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Command required"));
        }
        
        try {
            // ⚠️ Issue: Executing arbitrary commands!
            Process process = Runtime.getRuntime().exec(command);
            
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream())
            );
            
            StringBuilder output = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
            
            return ResponseEntity.ok(Map.of("output", output.toString()));
            
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", ex.getMessage()));
        }
    }
}
