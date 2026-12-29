package com.paisabuddy.backend.controller;

import com.paisabuddy.backend.dto.AuthResponse;
import com.paisabuddy.backend.dto.LoginRequest;
import com.paisabuddy.backend.dto.RegisterRequest;
import com.paisabuddy.backend.dto.UserResponse;
import com.paisabuddy.backend.model.User;
import com.paisabuddy.backend.security.JwtService;
import com.paisabuddy.backend.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;

    public AuthController(AuthService authService, JwtService jwtService) {
        this.authService = authService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(authService.register(request)));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        User user = authService.login(request.email(), request.password());
        return ResponseEntity.ok(new AuthResponse(jwtService.generateToken(user.getEmail()), UserResponse.from(user)));
    }
}
