package com.logitrack.controller;

import com.logitrack.dto.LoginRequest;
import com.logitrack.dto.RegistroRequest;
import com.logitrack.dto.SesionResponse;
import com.logitrack.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Autenticación", description = "Registro, login y logout con sesión")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final UsuarioService usuarioService;

    @Operation(summary = "Registrar usuario", description = "Crea un usuario con rol EMPLEADO")
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public SesionResponse registrar(@Valid @RequestBody RegistroRequest request) {
        return usuarioService.registrar(request);
    }

    @Operation(summary = "Iniciar sesión",
            description = "Valida usuario y contraseña y crea la sesión (cookie JSESSIONID)")
    @PostMapping("/login")
    public SesionResponse login(@Valid @RequestBody LoginRequest request,
                                HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));

        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(auth);
        SecurityContextHolder.setContext(contexto);
        securityContextRepository.saveContext(contexto, httpRequest, httpResponse);

        return respuesta(auth);
    }

    @Operation(summary = "Usuario de la sesión actual")
    @GetMapping("/me")
    public SesionResponse me(Authentication auth) {
        return respuesta(auth);
    }

    private SesionResponse respuesta(Authentication auth) {
        String rol = auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        return new SesionResponse(auth.getName(), rol);
    }
}