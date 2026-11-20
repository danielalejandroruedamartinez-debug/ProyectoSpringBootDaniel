package com.logitrack.service;

import com.logitrack.dto.RegistroRequest;
import com.logitrack.dto.SesionResponse;
import com.logitrack.exception.ReglaNegocioException;
import com.logitrack.model.Rol;
import com.logitrack.model.Usuario;
import com.logitrack.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public SesionResponse registrar(RegistroRequest req) {
        if (usuarioRepository.existsByUsername(req.username()))
            throw new ReglaNegocioException("El usuario '" + req.username() + "' ya existe");
        Usuario u = new Usuario(null, req.username(), passwordEncoder.encode(req.password()), Rol.EMPLEADO);
        usuarioRepository.save(u);
        return new SesionResponse(u.getUsername(), u.getRol().name());
    }
}
