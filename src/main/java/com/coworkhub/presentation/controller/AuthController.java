package com.coworkhub.presentation.controller;

import com.coworkhub.business.service.AuthService;
import com.coworkhub.presentation.dto.LoginRequest;
import com.coworkhub.presentation.dto.LoginResponse;
import com.coworkhub.presentation.dto.PerfilResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request.username(), request.password());
    }

    @GetMapping("/perfil")
    public PerfilResponse perfil() {
        return authService.perfil();
    }
}
