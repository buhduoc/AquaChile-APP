package com.example.AquaCheck_Backend.Service;

import com.example.AquaCheck_Backend.Model.Usuario;
import com.example.AquaCheck_Backend.Repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class IdentidadService {

    private final UsuarioRepository repository;

    public IdentidadService(UsuarioRepository repository) {
        this.repository = repository;
    }

    public Usuario usuarioActual() {

        var auth = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (auth == null || !auth.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no autenticado"
            );
        }

        return repository.findByUsuarioIgnoreCase(auth.getName())
                .filter(u -> Boolean.TRUE.equals(u.getAprobada()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuario no autorizado"
                ));
    }

    public boolean esSupervisor() {
        return "Supervisor".equalsIgnoreCase(
                usuarioActual().getRol()
        );
    }

    public boolean puedeAcceder(Long creadorId) {

        Usuario usuario = usuarioActual();

        return "Supervisor".equalsIgnoreCase(usuario.getRol())
                || (creadorId != null
                && creadorId.equals(usuario.getId()));
    }

    public void verificarAcceso(Long creadorId) {

        if (!puedeAcceder(creadorId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permiso para acceder a este registro"
            );
        }
    }
}