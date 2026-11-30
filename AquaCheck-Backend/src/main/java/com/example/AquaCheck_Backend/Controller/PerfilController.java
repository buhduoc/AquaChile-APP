package com.example.AquaCheck_Backend.Controller;

import com.example.AquaCheck_Backend.Model.Usuario;
import com.example.AquaCheck_Backend.Repository.UsuarioRepository;
import com.example.AquaCheck_Backend.Service.IdentidadService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/perfil")
public class PerfilController {

    private final UsuarioRepository repository;
    private final IdentidadService identidad;

    public PerfilController(
        UsuarioRepository repository,
        IdentidadService identidad
    ) {
        this.repository = repository;
        this.identidad = identidad;
    }

    public record Edicion(
        @NotBlank @Size(max = 150)
        String nombre,

        @NotBlank @Email @Size(max = 150)
        String correo,

        @NotBlank @Size(max = 30)
        String telefono,

        @NotNull @Min(18) @Max(100)
        Integer edad,

        @NotNull @DecimalMin("30") @DecimalMax("300")
        Double pesoKg,

        @NotNull @DecimalMin("100") @DecimalMax("250")
        Double alturaCm,

        @NotNull
        Boolean examenPreocupacionalVigente,

        @NotNull
        Boolean testEsfuerzoVigente,

        @NotNull @Min(0) @Max(100)
        Integer puntajeEscuelaCalbuco
    ) {}

    public record Perfil(
        Long id,
        String nombre,
        String rol,
        String rut,
        String correo,
        String telefono,
        Integer edad,
        Double pesoKg,
        Double alturaCm,
        Boolean examenPreocupacionalVigente,
        Boolean testEsfuerzoVigente,
        Integer puntajeEscuelaCalbuco
    ) {}

    @GetMapping
    public Perfil obtener() {
        return convertir(identidad.usuarioActual());
    }

    @PutMapping
    public Perfil actualizar(
        @Valid @RequestBody Edicion datos
    ) {
        Usuario u = identidad.usuarioActual();

        u.setNombre(datos.nombre().trim());
        if (repository.existsByCorreoIgnoreCaseAndIdNot(
            datos.correo().trim(), u.getId()
        )) {
            throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.CONFLICT,
                "El correo ya esta registrado"
            );
        }

        u.setCorreo(datos.correo().trim());
        u.setTelefono(datos.telefono().trim());
        u.setEdad(datos.edad());
        u.setPesoKg(datos.pesoKg());
        u.setAlturaCm(datos.alturaCm());

        u.setExamenPreocupacionalVigente(
            datos.examenPreocupacionalVigente()
        );

        u.setTestEsfuerzoVigente(
            datos.testEsfuerzoVigente()
        );

        u.setPuntajeEscuelaCalbuco(
            datos.puntajeEscuelaCalbuco()
        );

        return convertir(repository.save(u));
    }

    private Perfil convertir(Usuario u) {
        return new Perfil(
            u.getId(),
            u.getNombre(),
            u.getRol(),
            u.getRut(),
            u.getCorreo(),
            u.getTelefono(),
            u.getEdad(),
            u.getPesoKg(),
            u.getAlturaCm(),
            u.getExamenPreocupacionalVigente(),
            u.getTestEsfuerzoVigente(),
            u.getPuntajeEscuelaCalbuco()
        );
    }
}