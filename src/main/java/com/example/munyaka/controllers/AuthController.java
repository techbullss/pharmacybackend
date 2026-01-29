package com.example.munyaka.controllers;

import com.example.munyaka.DTO.LoginRequest;
import com.example.munyaka.DTO.LoginResponse;
import com.example.munyaka.config.JwtTokenProvider;
import com.example.munyaka.services.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true")
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest loginRequest,
                                               HttpServletResponse response) {
        try {
            LoginResponse loginResponse = userService.authenticateUser(
                    loginRequest.getEmail(),
                    loginRequest.getPassword()
            );

            if (loginResponse.isSuccess()) {
                // Generate JWT token
                String token = jwtTokenProvider.generateToken(loginRequest.getEmail());

                // Create secure cookie
                ResponseCookie cookie = ResponseCookie.from("jwt", token)
                        .httpOnly(true)
                        .secure(false) // Set to true in production with HTTPS
                        .path("/")
                        .maxAge(24 * 60 * 60) // 24 hours
                        .sameSite("Lax") // Helps with CSRF protection
                        .build();

                // Add cookie to response
                response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

                return ResponseEntity.ok(loginResponse);
            } else {
                return ResponseEntity.badRequest().body(loginResponse);
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                    new LoginResponse(false, "Login failed: " + e.getMessage())
            );
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletResponse response) {
        // Clear the JWT cookie
        ResponseCookie cookie = ResponseCookie.from("jwt", "")
                .httpOnly(true)
                .secure(false)
                .path("/")
                .maxAge(0) // Immediately expire
                .sameSite("Lax")
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return ResponseEntity.ok().body("Logged out successfully");
    }

    @GetMapping("/validate")
    public ResponseEntity<?> validateToken(@CookieValue(name = "jwt", required = false) String token) {
        if (token != null && jwtTokenProvider.validateToken(token)) {
            String email = jwtTokenProvider.getEmailFromToken(token);
            return ResponseEntity.ok().body("Token is valid for user: " + email);
        }
        return ResponseEntity.status(401).body("Invalid or missing token");
    }
}