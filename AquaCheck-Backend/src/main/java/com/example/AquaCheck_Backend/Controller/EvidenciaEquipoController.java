package com.example.AquaCheck_Backend.Controller;

import com.example.AquaCheck_Backend.Dto.EvidenciaEquipoRequestDTO;
import com.example.AquaCheck_Backend.Model.EvidenciaEquipo;
import com.example.AquaCheck_Backend.Service.EvidenciaEquipoService;
import com.example.AquaCheck_Backend.Service.IdentidadService;
import com.example.AquaCheck_Backend.Service.PreChequeoService;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/evidencias")
public class EvidenciaEquipoController {

    private final EvidenciaEquipoService service;
    private final IdentidadService identidad;
    private final PreChequeoService preChequeos;

    public EvidenciaEquipoController(
            EvidenciaEquipoService service,
            IdentidadService identidad,
            PreChequeoService preChequeos) {
        this.identidad = identidad;
        this.preChequeos = preChequeos;
        this.service = service;
    }


    //GET Listar todas las Evidencias
    @GetMapping
    public List<EvidenciaEquipo> listar(){
        return service.listar().stream()
                .filter(e -> puedeConsultar(e.getIdFaena()))
                .toList();
    }

    //GET Buscar por ID
    @GetMapping("/{id}")
    public EvidenciaEquipo buscarPorId(@PathVariable Long id){
        var evidencia = service.buscarPorId(id);
        verificarFaena(evidencia.getIdFaena());
        return evidencia;
    }

    //GET buscar por Faena
    @GetMapping("/faena/{idFaena}")
    public List<EvidenciaEquipo> buscarPorFaena(@PathVariable String idFaena){
        verificarFaena(idFaena);
        return service.buscarPorFaena(idFaena);
    }

    //POST registrar Evidencia de equipo
    @PostMapping
    public ResponseEntity<EvidenciaEquipo> registrar(@Valid @RequestBody EvidenciaEquipoRequestDTO dto){

        EvidenciaEquipo evidencia = convertirDto(dto);
        verificarFaena(evidencia.getIdFaena());

        EvidenciaEquipo nueva = service.crearEvidenciaEquipo(evidencia);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(nueva);
    }

    //PUT actualizar evidencias
    @PutMapping("/{id}")
    public ResponseEntity<EvidenciaEquipo> actualizar(@PathVariable Long id, @Valid @RequestBody EvidenciaEquipoRequestDTO dto){

        EvidenciaEquipo evidencia = convertirDto(dto);
        verificarFaena(evidencia.getIdFaena());

        var anterior = service.buscarPorId(id);
        verificarFaena(anterior.getIdFaena());

        if (!java.util.Objects.equals(
                anterior.getIdFaena(), evidencia.getIdFaena())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se puede cambiar la faena de una evidencia");
        }

        EvidenciaEquipo actualizada =
                service.actualizarEvidencia(id,evidencia);

        return  ResponseEntity
                .ok(actualizada);

    }


    //DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id){
        verificarFaena(service.buscarPorId(id).getIdFaena());
        service.eliminar(id);

        return ResponseEntity.noContent().build();
    }

    // CONVERTIR DTO → ENTIDAD
    private EvidenciaEquipo convertirDto(
            EvidenciaEquipoRequestDTO dto
    ) {

        EvidenciaEquipo evidencia =
                new EvidenciaEquipo();

        evidencia.setIdEquipo(
                dto.getIdEquipo()
        );

        evidencia.setNombreEquipo(
                dto.getNombreEquipo()
        );

        evidencia.setObligatoria(
                dto.getObligatoria()
        );

        evidencia.setUriFotoActual(
                dto.getUriFotoActual()
        );

        evidencia.setFotoReferencia(
                dto.getFotoReferencia()
        );

        evidencia.setFechaHora(
                dto.getFechaHora()
        );

        evidencia.setIdFaena(
                dto.getIdFaena()
        );

        evidencia.setResponsable(
                dto.getResponsable()
        );

        return evidencia;
    }

    private void verificarFaena(String idFaena) {
        Long id;

        try {
            id = Long.valueOf(idFaena);
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Identificador de faena invalido");
        }

        var preChequeo = preChequeos.buscarPorId(id);

        identidad.verificarAcceso(
                preChequeo.getCreadorUsuarioId());
    }

    private boolean puedeConsultar(String idFaena) {
        try {
            verificarFaena(idFaena);
            return true;
        } catch (ResponseStatusException e) {
            if (e.getStatusCode().value() == 400 ||
                e.getStatusCode().value() == 403 ||
                e.getStatusCode().value() == 404) {
                return false;
            }
            throw e;
        }
    }
}
