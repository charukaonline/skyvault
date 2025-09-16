package com.skyvault.server.controller;

import com.skyvault.server.dto.AuthResponse;
import com.skyvault.server.dto.LoginRequest;
import com.skyvault.server.dto.SignupRequest;
import com.skyvault.server.exception.PendingApprovalException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import com.skyvault.server.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"}, allowCredentials = "true")
public class AuthController {
    private final UserService userService;
    private final com.skyvault.server.service.RefreshTokenService refreshTokenService;
    
    @PostMapping("/signup")
    public ResponseEntity<?> register(@Valid @RequestBody SignupRequest request) {
        try {
            AuthResponse response = userService.registerUser(request);
            // If refresh token present in response, move it to HttpOnly cookie
            if (response.getRefreshToken() != null) {
                // build cookie
                boolean secure = false; // default to false to allow localhost during dev
                ResponseCookie cookie = ResponseCookie.from("refreshToken", response.getRefreshToken())
                        .httpOnly(true)
                        .secure(secure)
                        .path("/")
                        .maxAge(7 * 24 * 60 * 60)
                        .sameSite("Lax")
                        .build();
                // clear refresh token from body
                response.setRefreshToken(null);
                return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie.toString()).body(response);
            }
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, String> error = new HashMap<>();
            error.put("message", e.getMessage());
            
            if ("Email already exists".equals(e.getMessage())) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
            }
            
            return ResponseEntity.badRequest().body(error);
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login (@Valid @RequestBody LoginRequest request) {
        try {
            AuthResponse response = userService.loginUser(request.getEmail(), request.getPassword());
            if (response.getRefreshToken() != null) {
                boolean secure = false;
                ResponseCookie cookie = ResponseCookie.from("refreshToken", response.getRefreshToken())
                        .httpOnly(true)
                        .secure(secure)
                        .path("/")
                        .maxAge(7 * 24 * 60 * 60)
                        .sameSite("Lax")
                        .build();
                response.setRefreshToken(null);
                return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie.toString()).body(response);
            }
            return ResponseEntity.ok(response);
        } catch (PendingApprovalException e) {
            Map<String, String> error = new HashMap<>();
            error.put("message", e.getMessage());
            error.put("type", "pending_approval");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
        } catch (RuntimeException e) {
            Map<String, String> error = new HashMap<>();
            error.put("message", e.getMessage());

            if ("Invalid email or password".equals(e.getMessage())) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
            }

            return ResponseEntity.badRequest().body(error);
        }
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(
            HttpServletRequest httpRequest,
            @org.springframework.web.bind.annotation.RequestBody(required = false) com.skyvault.server.dto.RefreshRequest requestBody,
            @org.springframework.web.bind.annotation.CookieValue(value = "refreshToken", required = false) String refreshCookie
    ) {
        try {
            String token = null;
            if (refreshCookie != null && !refreshCookie.isBlank()) {
                token = refreshCookie;
            } else if (requestBody != null && requestBody.getRefreshToken() != null) {
                token = requestBody.getRefreshToken();
            }

            if (token == null) {
                Map<String, String> error = new HashMap<>();
                error.put("message", "No refresh token provided");
                return ResponseEntity.badRequest().body(error);
            }

            AuthResponse response = userService.refreshAccessToken(token);
            // set rotated refresh token into cookie if returned
            if (response.getRefreshToken() != null) {
                boolean secure = httpRequest.isSecure();
                ResponseCookie cookie = ResponseCookie.from("refreshToken", response.getRefreshToken())
                        .httpOnly(true)
                        .secure(secure)
                        .path("/")
                        .maxAge(7 * 24 * 60 * 60)
                        .sameSite("Lax")
                        .build();
                response.setRefreshToken(null);
                return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie.toString()).body(response);
            }

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, String> error = new HashMap<>();
            error.put("message", e.getMessage());
            if ("Refresh token expired".equals(e.getMessage())) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
            }
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(
            HttpServletRequest httpRequest,
            @org.springframework.web.bind.annotation.CookieValue(value = "refreshToken", required = false) String refreshCookie
    ) {
        // Delete token from DB if present
        if (refreshCookie != null && !refreshCookie.isBlank()) {
            try {
                refreshTokenService.deleteByToken(refreshCookie);
            } catch (Exception ignored) {
            }
        }

        // Clear cookie
        ResponseCookie cookie = ResponseCookie.from("refreshToken", "")
                .httpOnly(true)
                .secure(httpRequest.isSecure())
                .path("/")
                .maxAge(0)
                .sameSite("Lax")
                .build();

        Map<String, String> resp = new HashMap<>();
        resp.put("message", "Logged out");
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie.toString()).body(resp);
    }
}
