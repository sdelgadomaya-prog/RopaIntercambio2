package es.safareyes.servicios;

import es.safareyes.Interfaces.IEstiloRepository;
import es.safareyes.Interfaces.IPerfilRepository;
import es.safareyes.Interfaces.IUsuarioRepository;
import es.safareyes.conversores.UsuarioMapper;
import es.safareyes.dtos.RegistroUsuarioDTO;
import es.safareyes.modelos.Estilo;
import es.safareyes.modelos.Perfil;
import es.safareyes.modelos.Usuario;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class RegistroService {

    private final IUsuarioRepository usuarioRepository;
    private final IPerfilRepository perfilRepository;
    private final IEstiloRepository estiloRepository;
    private final UsuarioMapper usuarioMapper;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Long registrar(RegistroUsuarioDTO dto) {

        // 1. Comprobar que las contraseñas coinciden
        if (!dto.getContrasena().equals(dto.getConfirmPassword())) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Las contraseñas no coinciden");
        }

        // 2. Comprobar la edad mínima
        if (dto.getFechaNacimiento() == null ||
                dto.getFechaNacimiento().isAfter(
                        LocalDate.now().minusYears(16))) {

            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Debes tener al menos 16 años");
        }

        String username = dto.getUsername().trim();
        String email = dto.getEmail().trim()
                .toLowerCase(Locale.ROOT);

        // 3. Comprobar si existe el nombre de usuario
        if (usuarioRepository.existsByUsernameIgnoreCase(username)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El nombre de usuario ya existe");
        }

        // 4. Comprobar si existe el email
        if (perfilRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un usuario con ese email");
        }

        // 5. Comprobar los estilos
        List<Long> ids = dto.getIdsEstilos();

        if (new HashSet<>(ids).size() != ids.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No puedes seleccionar estilos repetidos");
        }

        List<Estilo> estilos = estiloRepository.findAllById(ids);

        if (estilos.size() != ids.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Uno o varios estilos no existen");
        }

        // 6. Crear usuario con MapStruct
        Usuario usuario = usuarioMapper.toUsuario(dto);

        usuario.setUsername(username);
        usuario.setRol("usuario");
        usuario.setContrasena(
                passwordEncoder.encode(dto.getContrasena()));

        usuarioRepository.save(usuario);

        // 7. Crear su perfil con MapStruct
        Perfil perfil = usuarioMapper.toPerfil(dto);

        perfil.setEmail(email);
        perfil.setUsuario(usuario);
        perfil.setEstilos(new HashSet<>(estilos));

        perfilRepository.save(perfil);

        return usuario.getId();
    }
}
