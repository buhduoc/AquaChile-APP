package com.example.AquaCheck_Backend.Controller;

import com.example.AquaCheck_Backend.Service.IdentidadService;
import com.example.AquaCheck_Backend.Service.PreChequeoService;

import com.example.AquaCheck_Backend.Dto.BitacoraRequestDTO;
import com.example.AquaCheck_Backend.Model.BitacoraPostInmersion;
import com.example.AquaCheck_Backend.Service.BitacoraPostInmersionService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;



import java.util.List;

@RestController
@RequestMapping("/api/bitacoras")
public class BitacoraPostInmersionController {

    private final BitacoraPostInmersionService service;
    private final IdentidadService identidad;
    private final PreChequeoService preChequeos;

    public BitacoraPostInmersionController(BitacoraPostInmersionService service, IdentidadService identidad, PreChequeoService preChequeos) {
        this.service = service;
        this.identidad = identidad;
        this.preChequeos = preChequeos;
    }

    //GET todas las bitacoras
    @GetMapping()
    public List<BitacoraPostInmersion> listarTodo() {
        return service.listar().stream()
                .filter(registro -> identidad.puedeAcceder(
                        registro.getCreadorUsuarioId()))
                .toList();
    }

    //GET buscar bitacora por ID
    @GetMapping("/{id}")
    public BitacoraPostInmersion listarPorId(@PathVariable Long id) {
        var registro = service.buscarBitacoraPorId(id);
        identidad.verificarAcceso(registro.getCreadorUsuarioId());
        return registro;
    }

    //POST crear nueva bitacora
    @PostMapping()
    public ResponseEntity<BitacoraPostInmersion> crearBitacora(@Valid @RequestBody BitacoraRequestDTO dto) {

        BitacoraPostInmersion bitacora = convertirDto(dto);

        if (bitacora.getPreChequeoId() != null) {
            identidad.verificarAcceso(
                preChequeos.buscarPorId(
                    bitacora.getPreChequeoId()
                ).getCreadorUsuarioId()
            );
        }
        var usuario = identidad.usuarioActual();
        bitacora.setCreadorUsuarioId(usuario.getId());
        bitacora.setCreadorNombre(usuario.getNombre());


        BitacoraPostInmersion creada = service.crearBitacora(bitacora);

        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    //PUT actualizar bitacora
    @PutMapping("/{id}")
    public ResponseEntity<BitacoraPostInmersion> actualizarBitacora(@PathVariable Long id, @Valid @RequestBody BitacoraRequestDTO dto) {

        identidad.verificarAcceso(
                service.buscarBitacoraPorId(id).getCreadorUsuarioId()
        );

        BitacoraPostInmersion bitacora = convertirDto(dto);

        if (bitacora.getPreChequeoId() != null) {
            identidad.verificarAcceso(
                preChequeos.buscarPorId(
                    bitacora.getPreChequeoId()
                ).getCreadorUsuarioId()
            );
        }

        BitacoraPostInmersion  actualizar = service.actualizarBitacora(id, bitacora);
        return ResponseEntity.ok(actualizar);
    }

    //DELETE eliminar Bitacora
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarBitacora(@PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    //PATCH marca como revisada
    @PatchMapping("/{id}/revisar")
    public ResponseEntity<BitacoraPostInmersion> revisar(@PathVariable Long id, @RequestParam String responsable) {

        BitacoraPostInmersion  revisar = service.revisar(id, identidad.usuarioActual().getNombre());
        return ResponseEntity.ok(revisar);
    }


    //
    private BitacoraPostInmersion convertirDto(
            BitacoraRequestDTO dto
    ) {

        BitacoraPostInmersion bitacora =
                new BitacoraPostInmersion();

        bitacora.setPreChequeoId(
                dto.getPreChequeoId()
        );

        bitacora.setCentro(
                dto.getCentro()
        );

        bitacora.setBuzo(
                dto.getBuzo()
        );

        bitacora.setFechaHora(
                dto.getFechaHora()
        );

        bitacora.setTiempoFondoMin(
                dto.getTiempoFondoMin()
        );

        bitacora.setProfundidadMaxM(
                dto.getProfundidadMaxM()
        );

        bitacora.setVelocidadDescensoMMin(
                dto.getVelocidadDescensoMMin()
        );

        bitacora.setVelocidadAscensoMMin(
                dto.getVelocidadAscensoMMin()
        );

        bitacora.setObservaciones(
                dto.getObservaciones()
        );

        bitacora.setBuzoId(dto.getBuzoId());
        bitacora.setFechaFinInmersion(dto.getFechaFinInmersion());

        return bitacora;
    }

}
