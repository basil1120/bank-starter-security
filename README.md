# Bank Security Starter

A production-grade Spring Boot starter for REST API security with JWT Bearer token and API Key authentication.

[![Java 17](https://img.shields.io/badge/Java-17-blue.svg)](https://openjdk.java.net/projects/jdk/17/)
[![Spring Boot 4.0.1](https://img.shields.io/badge/Spring%20Boot-4.0.1-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![License](https://img.shields.io/badge/License-Proprietary-red.svg)]()

## Features

✅ **JWT Bearer Token Authentication**

- Automatic JWT validation and authentication
- Configurable secret key and expiration
- Support for custom claims and roles

✅ **API Key Authentication**

- HTTP header-based API key validation
- Multiple client support with unique keys
- Configurable header name

✅ **Flexible Security Rules**

- Define public endpoints (no authentication required)
- Configure protected endpoints with role requirements
- Ant-style path pattern matching

✅ **Production-Ready**

- Comprehensive logging with SLF4J
- Actuator endpoint sanitization
- CORS configuration support
- Session management (Stateless by default)
- CSRF protection (configurable)

✅ **Easy Integration**

- Spring Boot auto-configuration
- IDE auto-completion for properties
- Zero boilerplate code
- Works with any Spring Boot 4.x application

## Table of Contents

- [Quick Start](#quick-start)
- [Installation](#installation)
- [Configuration](#configuration)
- [Usage Examples](#usage-examples)
- [API Documentation](#api-documentation)
- [Security Best Practices](#security-best-practices)
- [Testing](#testing)
- [Troubleshooting](#troubleshooting)

## Quick Start

### 1. Add Dependency

Add the starter to your Spring Boot project:

```xml
<dependency>
    <groupId>com.kcbbank.platform</groupId>
    <artifactId>bank-starter-security</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### 2. Configure Properties

Add to your `application.yaml`:

```yaml
bank:
  security:
    enabled: true
    jwt:
      enabled: true
      secret: ${JWT_SECRET:your-base64-encoded-secret-min-256-bits}
      expiration-ms: 3600000 # 1 hour
    api-key:
      enabled: true
      keys:
        client1: ${API_KEY_CLIENT1:BANK-INT-KEY-001}
        client2: ${API_KEY_CLIENT2:BANK-INT-KEY-002}
    public-endpoints:
      - /actuator/health/**
      - /api/public/**
      - /api/token
```

### 3. Use in Your Application

```java
@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    @GetMapping
    public List<Customer> getAllCustomers() {
        // This endpoint requires authentication (JWT or API Key)
        return customerService.findAll();
    }
}
```

### 4. Generate JWT Token

```java
@RestController
@RequestMapping("/api/token")
public class TokenController {

    @Autowired
    private JwtUtil jwtUtil;

    @PostMapping
    public TokenResponse generateToken(@RequestBody LoginRequest request) {
        // Validate credentials (implement your logic)
        String token = jwtUtil.generateToken(
            request.getUsername(),
            3600000L  // 1 hour
        );
        return new TokenResponse(token);
    }
}
```

### 5. Make Authenticated Requests

**Using JWT:**

```bash
curl -H "Authorization: Bearer <jwt-token>" \
     http://localhost:8080/api/customers
```

**Using API Key:**

```bash
curl -H "X-API-KEY: BANK-INT-KEY-001" \
     http://localhost:8080/api/customers
```

## Installation

### Prerequisites

- Java 17 or higher
- Spring Boot 4.0.1 or higher
- Maven 3.6+ or Gradle 7.0+

### Maven Installation

```xml
<dependencies>
    <dependency>
        <groupId>com.kcbbank.platform</groupId>
        <artifactId>bank-starter-security</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </dependency>
</dependencies>
```

### Build From Source

```bash
git clone <repository-url>
cd bank-starter-security
mvn clean install
```

## Configuration

### Complete Configuration Reference

```yaml
bank:
  security:
    # Global enable/disable switch
    enabled: true

    # JWT Configuration
    jwt:
      enabled: true
      secret: your-base64-encoded-secret # REQUIRED if JWT enabled
      expiration-ms: 3600000 # Token expiration (1 hour)
      header-name: Authorization # HTTP header name
      token-prefix: "Bearer " # Token prefix
      validate-expiration: true # Validate token expiration
      default-role: ROLE_API_CLIENT # Default role for JWT users

    # API Key Configuration
    api-key:
      enabled: true
      header-name: X-API-KEY # HTTP header name
      keys: # Map of client-id: api-key
        internal-system: BANK-INT-KEY-001
        partner-app: PARTNER-KEY-002
      default-role: ROLE_API_CLIENT # Default role for API key users

    # Public endpoints (no authentication required)
    public-endpoints:
      - /actuator/health/**
      - /actuator/info
      - /api/public/**
      - /api/token
      - /api/token/**

    # Protected endpoints (require API_CLIENT role)
    protected-endpoints:
      - /api/customers/**
      - /api/accounts/**

    # Session Management
    session:
      creation-policy: STATELESS # ALWAYS, NEVER, IF_REQUIRED, STATELESS

    # CSRF Protection
    csrf:
      enabled: false # Typically false for REST APIs

    # CORS Configuration
    cors:
      enabled: false
      allowed-origins:
        - http://localhost:3000
        - https://yourdomain.com
      allowed-methods:
        - GET
        - POST
        - PUT
        - DELETE
        - OPTIONS
      allowed-headers:
        - "*"
      allow-credentials: true
      max-age: 3600
```

### Environment Variables

For production, use environment variables:

```yaml
bank:
  security:
    jwt:
      secret: ${JWT_SECRET}
    api-key:
      keys:
        client1: ${API_KEY_CLIENT1}
        client2: ${API_KEY_CLIENT2}
```

```bash
export JWT_SECRET=$(openssl rand -base64 32)
export API_KEY_CLIENT1="SECURE-KEY-$(uuidgen)"
export API_KEY_CLIENT2="SECURE-KEY-$(uuidgen)"
```

### Generating JWT Secret

The JWT secret must be at least 256 bits (32 bytes) when base64-decoded:

```bash
# Linux/macOS
openssl rand -base64 32

# Output example:
# K7gNU3sdo+OL0wNhqoVWhr3g6s1xYv72ol/pe/Unols=
```

## Usage Examples

### Example 1: REST API with JWT Authentication

```java
@RestController
@RequestMapping("/api")
public class ApiController {

    @Autowired
    private JwtUtil jwtUtil;

    // Public endpoint - no authentication required
    @PostMapping("/token")
    public TokenResponse login(@RequestBody LoginRequest request) {
        // Validate credentials (implement your logic)
        validateCredentials(request);

        String token = jwtUtil.generateToken(
            request.getUsername(),
            3600000L
        );
        return new TokenResponse(token);
    }

    // Protected endpoint - requires JWT or API Key
    @GetMapping("/customers")
    public List<Customer> getCustomers(Principal principal) {
        String username = principal.getName();
        log.info("User {} accessed customers", username);
        return customerService.findAll();
    }

    // Get authenticated user info
    @GetMapping("/me")
    public UserInfo getCurrentUser(Authentication authentication) {
        return new UserInfo(
            authentication.getName(),
            authentication.getAuthorities()
        );
    }
}
```

### Example 2: Microservice with API Key

```java
@RestController
@RequestMapping("/api/internal")
public class InternalApiController {

    // Only accessible via API Key (configured for internal services)
    @GetMapping("/stats")
    public Statistics getStatistics(Principal principal) {
        String clientId = principal.getName();
        log.info("Internal call from: {}", clientId);
        return statisticsService.getStats();
    }
}
```

### Example 3: Mixed Authentication

```java
@RestController
public class MixedAuthController {

    @GetMapping("/api/data")
    public ResponseEntity<Data> getData(Authentication authentication) {
        // Works with both JWT and API Key
        String principal = authentication.getName();
        boolean isApiKey = authentication.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_API_CLIENT"));

        log.info("Access by {} (API Key: {})", principal, isApiKey);
        return ResponseEntity.ok(dataService.getData());
    }
}
```

### Example 4: Custom Token Generation with Claims

```java
@Service
public class CustomTokenService {

    @Autowired
    private JwtUtil jwtUtil;

    public String generateTokenWithClaims(User user) {
        // For custom claims, extend JwtUtil or use it as base
        return jwtUtil.generateToken(
            user.getUsername(),
            user.getTokenExpirationMs()
        );
    }
}
```

## API Documentation

### JwtUtil Methods

```java
public class JwtUtil {

    // Generate JWT token
    public String generateToken(String subject, long expirationMillis);

    // Validate token and return claims
    public Jws<Claims> validateToken(String token) throws JwtException;

    // Extract subject from token
    public String getSubject(String token);
}
```

### SecurityProperties

Access properties programmatically:

```java
@Service
public class MyService {

    @Autowired
    private SecurityProperties securityProperties;

    public void checkConfig() {
        boolean jwtEnabled = securityProperties.getJwt().isEnabled();
        long expiration = securityProperties.getJwt().getExpirationMs();
        Map<String, String> apiKeys = securityProperties.getApiKey().getKeys();
    }
}
```

## Security Best Practices

### 1. Secret Management

❌ **Don't** hardcode secrets in code or config files:

```yaml
# BAD
bank.security.jwt.secret: my-secret-key
```

✅ **Do** use environment variables or secret managers:

```yaml
# GOOD
bank.security.jwt.secret: ${JWT_SECRET}
```

### 2. Token Expiration

- **Short-lived tokens**: 15-60 minutes for user sessions
- **Long-lived tokens**: 1-24 hours for service-to-service
- **Refresh tokens**: Implement token refresh mechanism

### 3. API Key Rotation

- Rotate API keys regularly (quarterly recommended)
- Maintain multiple keys per client for zero-downtime rotation
- Log all API key usage for audit trails

### 4. HTTPS Only

Always use HTTPS in production:

```yaml
server:
  ssl:
    enabled: true
    key-store: classpath:keystore.p12
    key-store-password: ${KEYSTORE_PASSWORD}
    key-store-type: PKCS12
```

### 5. Rate Limiting

Combine with rate limiting for API protection:

```java
@Configuration
public class RateLimitConfig {
    @Bean
    public RateLimiter rateLimiter() {
        return RateLimiter.create(100.0); // 100 requests/second
    }
}
```

### 6. Logging

- Log authentication successes and failures
- Mask sensitive data (tokens, keys) in logs
- Use correlation IDs for request tracing

## Testing

### Unit Testing

```java
@SpringBootTest
class SecurityIntegrationTest {

    @Autowired
    private JwtUtil jwtUtil;

    @Test
    void testJwtAuthentication() {
        String token = jwtUtil.generateToken("testuser", 3600000);
        assertNotNull(token);

        String subject = jwtUtil.getSubject(token);
        assertEquals("testuser", subject);
    }
}
```

### Integration Testing

```java
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class ApiSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @Test
    void testProtectedEndpoint_WithValidJwt() throws Exception {
        String token = jwtUtil.generateToken("testuser", 3600000);

        mockMvc.perform(get("/api/customers")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void testProtectedEndpoint_WithValidApiKey() throws Exception {
        mockMvc.perform(get("/api/customers")
                .header("X-API-KEY", "TEST-KEY-001"))
                .andExpect(status().isOk());
    }

    @Test
    void testProtectedEndpoint_WithoutAuth() throws Exception {
        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testPublicEndpoint() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }
}
```

### Running Tests

```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=SecurityAutoConfigurationTest

# Run with coverage
mvn clean test jacoco:report
```

## Troubleshooting

### Common Issues

#### 1. "JWT secret is required" Error

**Problem**: Application fails to start

```
IllegalStateException: JWT secret is required when JWT authentication is enabled
```

**Solution**: Configure JWT secret in application.yaml or environment variable:

```yaml
bank.security.jwt.secret: ${JWT_SECRET}
```

#### 2. 401 Unauthorized for All Requests

**Problem**: Even public endpoints return 401

**Solution**: Check public-endpoints configuration:

```yaml
bank:
  security:
    public-endpoints:
      - /actuator/health/**
      - /api/public/**
```

#### 3. JWT Token Not Working

**Problem**: Valid JWT token rejected

**Checklist**:

- ✅ Token format: `Bearer <token>`
- ✅ Token not expired
- ✅ Secret key matches
- ✅ Header name is `Authorization` (or custom configured)

**Debug**:

```yaml
logging:
  level:
    com.kcbbank.platform.security: DEBUG
```

#### 4. API Key Not Recognized

**Problem**: Valid API key returns 401

**Solution**: Verify key configuration:

```yaml
bank:
  security:
    api-key:
      keys:
        client1: YOUR-KEY-HERE # Exact match required
```

#### 5. CORS Issues

**Problem**: Browser blocks requests

**Solution**: Enable and configure CORS:

```yaml
bank:
  security:
    cors:
      enabled: true
      allowed-origins:
        - http://localhost:3000
```

### Enable Debug Logging

```yaml
logging:
  level:
    com.kcbbank.platform.security: DEBUG
    org.springframework.security: DEBUG
```

### Health Check

Verify security starter is loaded:

```bash
curl http://localhost:8080/actuator/health
```

## Performance Considerations

- **JWT Validation**: ~0.1ms per request
- **API Key Lookup**: O(1) HashMap lookup
- **No Database Calls**: Stateless authentication
- **Thread-Safe**: All components are thread-safe

## Roadmap

- [ ] Support for OAuth2/OpenID Connect
- [ ] Integration with Redis for token blacklisting
- [ ] Role-based access control (RBAC) with custom annotations
- [ ] API key usage analytics
- [ ] Multi-tenancy support

## Support

For issues, questions, or contributions:

Internal Platform Team - KCB Group - Business Services Solutions Department
📧 [bssolutions@kcbgroup.com](mailto:bssolutions@kcbgroup.com)

## License

Proprietary - KCB Bank Platform Team

---

**Version**: 1.0.0-SNAPSHOT  
**Last Updated**: January 2026  
**Maintained By**: KCB Bank Platform Team
