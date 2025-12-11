package com.example.auth.controller;

import com.example.auth.config.JwtTokenProvider;
import com.example.auth.dto.LoginRequest;
import com.example.auth.dto.RegisterRequest;
import com.example.auth.entity.Role;
import com.example.auth.repository.UserRepository;
import com.example.auth.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final RestTemplate restTemplate;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder,
            JwtTokenProvider tokenProvider, RestTemplate restTemplate) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.restTemplate = restTemplate;
    }

    // Login
    @Operation(summary = "Login", description = "Authenticate user and return JWT")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "JWT token", content = @Content(mediaType = "text/plain", schema = @Schema(type = "string"))),
            @ApiResponse(responseCode = "401", description = "Invalid credentials")
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, description = "Login payload", content = @Content(schema = @Schema(implementation = com.example.auth.dto.LoginRequest.class)))
    @PostMapping("/login")
    public ResponseEntity<?> authenticateUser(@RequestBody LoginRequest loginRequest) {
        Optional<User> userOptional = userRepository.findByUsername(loginRequest.getUsername());

        if (userOptional.isEmpty()
                || !passwordEncoder.matches(loginRequest.getPassword(), userOptional.get().getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid credentials");
        }

        // Ensure user exists in the user microservice for downstream device assignments
        ensureUserExists(userOptional.get());

        String jwt = tokenProvider.generateToken(userOptional.get());
        return ResponseEntity.ok(jwt);
    }

    // Register
    @Operation(summary = "Register", description = "Create new user")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User registered successfully"),
            @ApiResponse(responseCode = "409", description = "Username already in use")
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, description = "Register payload", content = @Content(schema = @Schema(implementation = com.example.auth.dto.RegisterRequest.class)))
    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@RequestBody RegisterRequest registerRequest) {
        if (userRepository.findByUsername(registerRequest.getUsername()).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Username already in use");
        }

        User user = new User(
                registerRequest.getUsername(),
                passwordEncoder.encode(registerRequest.getPassword()),
                Role.CLIENT);

        userRepository.save(user);

        // Also save the user to the user microservice
        try {
            Map<String, Object> person = new HashMap<>();
            person.put("name", user.getUsername());
            person.put("address", "Default Address");
            person.put("age", 25);
            restTemplate.postForObject("http://user-service:8081/people", person, Void.class);
        } catch (Exception e) {
            // Log the error, but don't fail the registration
            System.err.println("Error saving user to user microservice: " + e.getMessage());
        }

        return ResponseEntity.ok("User registered successfully");
    }

    private void ensureUserExists(User user) {
        try {
            restTemplate.getForEntity(
                    "http://user-service:8081/internal/sync/users/by-name/" + user.getUsername(),
                    Void.class);
        } catch (HttpClientErrorException.NotFound ex) {
            try {
                Map<String, Object> person = new HashMap<>();
                person.put("name", user.getUsername());
                person.put("address", "Default Address");
                person.put("age", 25);
                restTemplate.postForEntity("http://user-service:8081/people", person, Void.class);
            } catch (Exception inner) {
                System.err.println("Failed to create user in user microservice: " + inner.getMessage());
            }
        } catch (ResourceAccessException ex) {
            System.err.println("User microservice unavailable during login sync: " + ex.getMessage());
        } catch (Exception ex) {
            System.err.println("Unexpected error during login sync: " + ex.getMessage());
        }
    }

    // Validate (header param)
    @Operation(summary = "Validate token", description = "Validate JWT and return user info in headers")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Valid token"),
            @ApiResponse(responseCode = "401", description = "Missing Authorization header"),
            @ApiResponse(responseCode = "403", description = "Invalid token")
    })
    @GetMapping("/validate")
    public ResponseEntity<?> validateToken(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        if (authorization == null || authorization.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing Authorization header");
        }
        try {
            var claims = tokenProvider.parseClaims(authorization);
            HttpHeaders headers = new HttpHeaders();
            headers.add("X-User-Name", claims.getSubject());
            Object role = claims.get("roles");
            if (role != null)
                headers.add("X-User-Role", role.toString());
            // If you add user id to claims in future, also set X-User-Id here
            return new ResponseEntity<>("OK", headers, HttpStatus.OK);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Invalid token");
        }
    }

    @DeleteMapping("/users/{username}")
    public ResponseEntity<?> deleteUser(@PathVariable String username) {
        Optional<User> userOptional = userRepository.findByUsername(username);
        if (userOptional.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }
        userRepository.delete(userOptional.get());
        return ResponseEntity.noContent().build();
    }

    // Internal Sync Endpoint (called by User Service)
    @Operation(summary = "Sync User", description = "Create user from User Service (Internal)")
    @PostMapping("/internal/sync-user")
    public ResponseEntity<?> syncUser(@RequestBody RegisterRequest registerRequest) {
        if (userRepository.findByUsername(registerRequest.getUsername()).isPresent()) {
            return ResponseEntity.ok("User already exists"); // Idempotent success
        }

        User user = new User(
                registerRequest.getUsername(),
                passwordEncoder.encode(registerRequest.getPassword()),
                Role.CLIENT); // Default role for synced users? Or pass role?

        userRepository.save(user);
        return ResponseEntity.ok("User synced successfully");
    }
}
