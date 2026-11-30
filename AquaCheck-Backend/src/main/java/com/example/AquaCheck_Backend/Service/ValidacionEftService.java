package com.example.AquaCheck_Backend.Service;

import com.example.AquaCheck_Backend.Model.PreChequeo;
import com.example.AquaCheck_Backend.Repository.UsuarioRepository;
import com.example.AquaCheck_Backend.Repository.BitacoraPostInmersionRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ValidacionEftService {

    private final UsuarioRepository usuarios;
    private final BitacoraPostInmersionRepository bitacoras;
    private final IdentidadService identidad;

    public ValidacionEftService(
        UsuarioRepository usuarios,
        BitacoraPostInmersionRepository bitacoras,
        IdentidadService identidad
    ) {
        this.usuarios = usuarios;
        this.bitacoras = bitacoras;
        this.identidad = identidad;
    }

    private record Descanso(
        boolean verificado,
        boolean disponible,
        Instant ultima
    ) {}

    private boolean habilitado(Long id) {

        if (id == null || id <= 0) return false;

        return usuarios.findById(id)
            .filter(u -> "Buzo".equalsIgnoreCase(u.getRol()))
            .filter(u -> Boolean.TRUE.equals(u.getAprobada()))
            .isPresent();
    }

    private Descanso consultarDescanso(Long id, Instant ahora) {

        if (!habilitado(id)) {
            return new Descanso(false, false, null);
        }

        var usuario = usuarios.findById(id).orElseThrow();
        var registros = bitacoras.findByBuzoId(id);

        boolean verificado = !registros.isEmpty();
        Instant ultima = null;

        for (var registro : registros) {
            try {
                Instant fin = Instant.parse(
                    registro.getFechaFinInmersion()
                );

                if (fin.isAfter(ahora)) {
                    verificado = false;
                    continue;
                }

                if (ultima == null || fin.isAfter(ultima)) {
                    ultima = fin;
                }

            } catch (Exception e) {
                verificado = false;
            }
        }

        boolean antiguos = bitacoras.findByBuzoIdIsNull()
            .stream()
            .anyMatch(r ->
                r.getBuzo() != null &&
                r.getBuzo().trim().equalsIgnoreCase(
                    usuario.getNombre().trim()
                )
            );

        if (antiguos) verificado = false;

        boolean disponible = verificado &&
            ultima != null &&
            !ahora.isBefore(ultima.plus(Duration.ofHours(24)));

        return new Descanso(verificado, disponible, ultima);
    }

    public void validar(
        PreChequeo p,
        List<String> bloqueos,
        List<String> advertencias
    ) {

        Instant ahora = Instant.now();

        Integer profundidad = p.getProfundidadMetros();

        if (profundidad == null ||
            profundidad < 1 || profundidad > 40) {
            bloqueos.add("Profundidad invalida");
        }

        Long principal = p.getBuzoPrincipalId();
        Long emergencia = p.getBuzoEmergenciaId();

        var usuarioActual = identidad.usuarioActual();

        if (!identidad.esSupervisor() &&
            !usuarioActual.getId().equals(principal)) {
            bloqueos.add("Identidad del buzo principal incorrecta");
        }

        boolean habilitado = habilitado(principal);

        p.setBuzoHabilitado(habilitado);

        if (!habilitado) {
            bloqueos.add("Cuenta del buzo no habilitada");
        } else {
            p.setBuzo(
                usuarios.findById(principal)
                    .orElseThrow().getNombre()
            );
        }

        if (emergencia == null ||
            emergencia.equals(principal)) {
            bloqueos.add("Buzo de emergencia invalido");
        }

        Descanso descansoPrincipal =
            consultarDescanso(principal, ahora);

        Descanso descansoEmergencia =
            consultarDescanso(emergencia, ahora);

        p.setHistorialVerificado(
            descansoPrincipal.verificado()
        );

        boolean emergenciaDisponible =
            emergencia != null &&
            !emergencia.equals(principal) &&
            descansoEmergencia.disponible();

        p.setEmergenciaDisponible(emergenciaDisponible);

        if (!emergenciaDisponible) {
            bloqueos.add("Buzo de emergencia no disponible");
        }

        if (!descansoPrincipal.disponible()) {
            bloqueos.add("Descanso de 24 horas no acreditado");
        }

        p.setUltimaInmersion(
            descansoPrincipal.ultima() == null
                ? null
                : descansoPrincipal.ultima()
                    .atZone(ZoneId.of("America/Santiago"))
                    .format(DateTimeFormatter.ofPattern(
                        "dd-MM-yyyy HH:mm"
                    ))
        );

        if (!Boolean.TRUE.equals(p.getAstVigente())) {
            bloqueos.add("Documento AST no vigente");
        }

        if (!Boolean.TRUE.equals(
                p.getExamenPreocupacionalVigente())) {
            bloqueos.add("Documento medico no vigente");
        }

        Integer puntaje = p.getPuntajeEscuelaCalbuco();

        if (puntaje == null || puntaje < 70 || puntaje > 100) {
            bloqueos.add("Puntaje de escuela invalido");
        }

        if (!"ABIERTO".equals(p.getEstadoPuerto())) {
            bloqueos.add("Puerto cerrado o sin verificar");
        }

        if (profundidad != null && profundidad > 20) {

            boolean tieneEvidencia =
                p.getFotosEquipamiento() != null &&
                p.getFotosEquipamiento().stream()
                    .anyMatch(this::fotoDisponible);

            if (!tieneEvidencia) {
                bloqueos.add(
                    "Fotografia de equipamiento obligatoria sobre 20 metros"
                );
            }
        }
    }

    private boolean fotoDisponible(String referencia) {

        if (referencia == null ||
            !referencia.matches(
                "/api/fotos/[a-f0-9]{64}\\.(jpg|png)"
            )) {
            return false;
        }

        try {
            String nombre = referencia.substring(
                "/api/fotos/".length()
            );

            var carpeta = java.nio.file.Path.of(
                System.getenv().getOrDefault(
                    "AQUA_FOTOS_DIR",
                    "uploads/fotos"
                )
            ).toAbsolutePath().normalize();

            var archivo = carpeta.resolve(nombre);

            if (!java.nio.file.Files.isRegularFile(archivo) ||
                java.nio.file.Files.size(archivo) == 0) {
                return false;
            }

            if (identidad.esSupervisor()) {
                return true;
            }

            var metadata = carpeta.resolve(nombre + ".owner");

            Long propietario = Long.valueOf(
                java.nio.file.Files.readString(metadata).trim()
            );

            return identidad.usuarioActual()
                .getId().equals(propietario);

        } catch (Exception e) {
            return false;
        }
    }
}