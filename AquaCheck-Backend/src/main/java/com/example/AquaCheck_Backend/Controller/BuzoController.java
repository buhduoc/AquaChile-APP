package com.example.AquaCheck_Backend.Controller;

import com.example.AquaCheck_Backend.Repository.UsuarioRepository;
import com.example.AquaCheck_Backend.Repository.BitacoraPostInmersionRepository;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.Duration;
import java.util.List;
import java.util.Comparator;

@RestController
@RequestMapping("/api/buzos")
public class BuzoController {

    private final UsuarioRepository usuarios;
    private final BitacoraPostInmersionRepository bitacoras;

    public BuzoController(
        UsuarioRepository usuarios,
        BitacoraPostInmersionRepository bitacoras
    ) {
        this.usuarios = usuarios;
        this.bitacoras = bitacoras;
    }

    public record BuzoResumen(
        Long id,
        String nombre,
        boolean habilitado,
        String disponibilidad,
        String ultimaInmersion,
        String proximaDisponibilidad,
        boolean historialVerificado
    ) {}

    @GetMapping
    public List<BuzoResumen> listar() {

        Instant ahora = Instant.now();

        var registrosAntiguos = bitacoras.findByBuzoIdIsNull();

        return usuarios.findAll().stream()
            .filter(u -> "Buzo".equalsIgnoreCase(u.getRol()))
            .filter(u -> Boolean.TRUE.equals(u.getAprobada()))
            .map(u -> {

                var registros = bitacoras.findByBuzoId(u.getId());

                boolean historialVerificado = !registros.isEmpty();

                Instant ultima = null;

                for (var registro : registros) {

                    if (registro.getFechaFinInmersion() == null) {
                        historialVerificado = false;
                        continue;
                    }

                    try {
                        Instant fin = Instant.parse(
                            registro.getFechaFinInmersion()
                        );

                        if (fin.isAfter(ahora)) {
                            historialVerificado = false;
                            continue;
                        }

                        if (ultima == null || fin.isAfter(ultima)) {
                            ultima = fin;
                        }

                    } catch (Exception e) {
                        historialVerificado = false;
                    }
                }

                boolean tieneRegistrosAntiguos =
                    registrosAntiguos.stream().anyMatch(r ->
                        r.getBuzo() != null &&
                        r.getBuzo().trim().equalsIgnoreCase(
                            u.getNombre().trim()
                        )
                    );

                if (tieneRegistrosAntiguos) {
                    historialVerificado = false;
                }

                Instant proxima = ultima == null
                    ? null
                    : ultima.plus(Duration.ofHours(24));

                String disponibilidad = "SIN_VERIFICAR";

                if (proxima != null && ahora.isBefore(proxima)) {
                    disponibilidad = "EN_DESCANSO";
                } else if (historialVerificado && proxima != null) {
                    disponibilidad = "DISPONIBLE";
                }

                return new BuzoResumen(
                    u.getId(),
                    u.getNombre(),
                    true,
                    disponibilidad,
                    ultima == null ? null : ultima.toString(),
                    proxima == null ? null : proxima.toString(),
                    historialVerificado
                );
            })
            .sorted(Comparator.comparing(BuzoResumen::nombre))
            .toList();
    }
}