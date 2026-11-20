package com.logitrack.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "LogiTrack S.A. - API de bodegas e inventario",
        version = "1.0",
        description = """
                Sistema de gestión y auditoría de bodegas.
                
                Para probar los endpoints protegidos: ejecuta POST /auth/login con tu usuario y contraseña.
                El navegador guarda la cookie de sesión y las demás peticiones desde esta página la usan automáticamente.
                Usuario de ejemplo: admin / admin123.
                """))
public class OpenApiConfig {
}
