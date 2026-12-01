package com.example.AquaCheck_Backend.Service;


import com.example.AquaCheck_Backend.Model.Usuario;
import com.example.AquaCheck_Backend.Repository.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository repository;
    private final org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder encoder = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();

    public UsuarioService(UsuarioRepository repository) {
        this.repository = repository;
    }

    //Listar
    public List<Usuario> listar() {
        return repository.findAll();
    }

    //Buscar por ID

    public Usuario buscarPorId(Long id) {
        return repository.findById(id)
                .orElseThrow(()->
                        new RuntimeException(
                                "Usuario no encontrado"
                        )
                );
    }


    // Crear
    public Usuario registrar(Usuario usuario) {

        if (!rutValido(usuario.getRut())) {
            throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.BAD_REQUEST,
                "RUT chileno invalido"
            );
        }

        if (usuario.getTelefono() == null ||
            !usuario.getTelefono().matches("\\+569[0-9]{8}")) {
            throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.BAD_REQUEST,
                "Telefono invalido. Formato requerido: +569XXXXXXXX"
            );
        }

        // El ID lo genera MySQL
        usuario.setId(null);

        String usuarioLimpio = limpiarUsuario(usuario.getUsuario());

        if (repository.existsByUsuarioIgnoreCase(usuarioLimpio)){
            throw new IllegalArgumentException(
                    "Ese usuario ya existe"
            );
        }

        if (usuario.getClave().length() < 6) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener al menos 6 caracteres"
            );
        }

        usuario.setUsuario(usuarioLimpio);
        usuario.setClave(encoder.encode(usuario.getClave()));

        // Una cuenta creada desde registro será Buzo
        usuario.setRol("Buzo");

        // Debe ser aprobada posteriormente,queda pendiente
        usuario.setAprobada(false);

        return repository.save(usuario);
    }


    // Actualizar

    public Usuario actualizar(
            Long id, Usuario datos
    ) {

        Usuario usuario = buscarPorId(id);


        usuario.setNombre(datos.getNombre());
        usuario.setRut(datos.getRut());
        usuario.setTelefono(datos.getTelefono());
        usuario.setCorreo(datos.getCorreo());


        if (datos.getClave() != null &&
                !datos.getClave().isBlank()) {

            if (datos.getClave().length() < 6) {

                throw new IllegalArgumentException(
                        "La contraseña debe tener al menos 6 caracteres"
                );
            }

            usuario.setClave(encoder.encode(datos.getClave()));
        }


        return repository.save(usuario);
    }

    // Eliminar

    public void eliminar(Long id) {
        Usuario usuario = buscarPorId(id);
        repository.delete(usuario);
    }

    //Aprobar cuenta

    public Usuario aprobar(Long id) {
        Usuario usuario = buscarPorId(id);
        usuario.setAprobada(true);
        return repository.save(usuario);
    }


    //Limpiar usuario

    private String limpiarUsuario(String usuario) {
        String texto = usuario.trim();

        if(texto.contains("@")) {
            return texto;
        }

        return texto.replace(".","");
    }

    private boolean rutValido(String valor) {
        if (valor == null) return false;

        String rut = valor.toUpperCase()
            .replace(".", "")
            .replace("-", "")
            .trim();

        if (!rut.matches("[0-9]{7,8}[0-9K]")) {
            return false;
        }

        String cuerpo = rut.substring(0, rut.length() - 1);

        if (Long.parseLong(cuerpo) == 0L) return false;

        int suma = 0;
        int factor = 2;

        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.digit(cuerpo.charAt(i), 10) * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }

        int resultado = 11 - suma % 11;

        char esperado = resultado == 11 ? '0'
            : resultado == 10 ? 'K'
            : Character.forDigit(resultado, 10);

        return rut.charAt(rut.length() - 1) == esperado;
    }
}
