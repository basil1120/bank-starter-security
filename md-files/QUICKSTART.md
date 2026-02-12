# Bank Security Starter - Quick Start Guide

Get up and running with bank-starter-security in 5 minutes!

## Step 1: Add Dependency (30 seconds)

Add to your `pom.xml`:

```xml
<dependency>
    <groupId>com.kcbbank.platform</groupId>
    <artifactId>bank-starter-security</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

## Step 2: Generate JWT Secret (30 seconds)

```bash
# Generate a secure 256-bit secret
openssl rand -base64 32

# Example output:
# K7gNU3sdo+OL0wNhqoVWhr3g6s1xYv72ol/pe/Unols=
```

## Step 3: Configure (1 minute)

Create/update `src/main/resources/application.yaml`:

```yaml
bank:
  security:
    enabled: true
    jwt:
      enabled: true
      secret: K7gNU3sdo+OL0wNhqoVWhr3g6s1xYv72ol/pe/Unols= # Use your generated secret
      expiration-ms: 3600000 # 1 hour
    api-key:
      enabled: true
      keys:
        mobile-app: MOBILE-APP-KEY-001
        partner-api: PARTNER-API-KEY-002
    public-endpoints:
      - /actuator/health/**
      - /api/token
      - /api/public/**
```

## Step 4: Create Token Endpoint (2 minutes)

```java
package com.yourcompany.api;

import com.kcbbank.platform.security.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AuthController {

    @Autowired
    private JwtUtil jwtUtil;

    @PostMapping("/token")
    public TokenResponse generateToken(@RequestBody LoginRequest request) {
        // TODO: Validate credentials against your user database

        // Generate JWT token
        String token = jwtUtil.generateToken(request.getUsername(), 3600000L);
        return new TokenResponse(token);
    }

    // DTOs
    record LoginRequest(String username, String password) {}
    record TokenResponse(String token) {}
}
```

## Step 5: Create Protected Endpoint (1 minute)

```java
package com.yourcompany.api;

import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    @GetMapping
    public List<Customer> getCustomers(Principal principal) {
        // This endpoint requires authentication (JWT or API Key)
        System.out.println("Authenticated user: " + principal.getName());
        return List.of(new Customer("John Doe"), new Customer("Jane Smith"));
    }

    record Customer(String name) {}
}
```

## Step 6: Test It! (30 seconds)

### Start your application:

```bash
mvn spring-boot:run
```

### Test public endpoint (no auth):

```bash
curl http://localhost:8080/actuator/health
# ✅ Should return: {"status":"UP"}
```

### Test protected endpoint (no auth):

```bash
curl http://localhost:8080/api/customers
# ❌ Should return: 401 Unauthorized
```

### Generate token:

```bash
curl -X POST http://localhost:8080/api/token \
  -H "Content-Type: application/json" \
  -d '{"username":"john","password":"test"}'
# Returns: {"token":"eyJhbGciOiJIUzI1NiJ9..."}
```

### Test with JWT:

```bash
export TOKEN="<your-token-from-above>"
curl -H "Authorization: Bearer $TOKEN" \
  http://localhost:8080/api/customers
# ✅ Should return: [{"name":"John Doe"},{"name":"Jane Smith"}]
```

### Test with API Key:

```bash
curl -H "X-API-KEY: MOBILE-APP-KEY-001" \
  http://localhost:8080/api/customers
# ✅ Should return: [{"name":"John Doe"},{"name":"Jane Smith"}]
```

## 🎉 You're Done!

Your API is now secured with JWT and API Key authentication!

## Next Steps

1. **Implement real credential validation** in the token endpoint
2. **Use environment variables** for secrets:

   ```yaml
   bank.security.jwt.secret: ${JWT_SECRET}
   ```

3. **Add more security features**:

   ```yaml
   bank:
     security:
       cors:
         enabled: true
         allowed-origins:
           - http://localhost:3000
   ```

4. **Review security best practices** in [README.md](README.md)

## Common Configurations

### Production Configuration

```yaml
bank:
  security:
    jwt:
      secret: ${JWT_SECRET} # From environment
      expiration-ms: 900000 # 15 minutes
    api-key:
      keys:
        client1: ${API_KEY_CLIENT1}
        client2: ${API_KEY_CLIENT2}
    csrf:
      enabled: false
    session:
      creation-policy: STATELESS
```

### Development Configuration

```yaml
bank:
  security:
    jwt:
      secret: dev-secret-K7gNU3sdo+OL0wNhqoVWhr3g6s1xYv72ol/pe
      expiration-ms: 86400000 # 24 hours
    public-endpoints:
      - /actuator/**
      - /api/token
      - /h2-console/** # For H2 database

logging:
  level:
    com.kcbbank.platform.security: DEBUG
```

### Disable Security (Testing Only)

```yaml
bank:
  security:
    enabled: false
```

## Troubleshooting

### Issue: Application won't start

**Error**: "JWT secret is required"

**Fix**: Add JWT secret to application.yaml:

```yaml
bank.security.jwt.secret: <your-base64-secret>
```

### Issue: Getting 401 for public endpoints

**Fix**: Add endpoint to public list:

```yaml
bank:
  security:
    public-endpoints:
      - /your/public/endpoint/**
```

### Issue: JWT token rejected

**Checklist**:

- ✅ Use `Authorization` header
- ✅ Prefix with `Bearer ` (note the space)
- ✅ Token not expired
- ✅ Correct secret key

## Need Help?

- 📖 Full documentation: [README.md](README.md)
- 🐛 Found a bug? Create an issue
Internal Platform Team - KCB Group - Business Services Solutions Department
📧 [bssolutions@kcbgroup.com](mailto:bssolutions@kcbgroup.com)

---

**Time to security: ~5 minutes** ⚡
