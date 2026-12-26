package es.safareyes.servicios;

import es.safareyes.Interfaces.IPerfilRepository;
import es.safareyes.dtos.LoginDTO;
import es.safareyes.dtos.LoginResponse;
import es.safareyes.dtos.RegistroUsuarioDTO;
import es.safareyes.modelos.Perfil;
import es.safareyes.modelos.Usuario;
import es.safareyes.security.JWTService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class UsuarioAplicacionService implements UserDetailsService {

    private final IPerfilRepository perfilRepository;
    private final PasswordEncoder passwordEncoder;
    private final JWTService jwtService;
    private final RegistroService registroService;

    // Buscar usuario por email
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) {

        Perfil perfil = perfilRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "No se ha encontrado el usuario"));

        Usuario usuario = perfil.getUsuario();

        return User.builder()
                .username(perfil.getEmail())
                .password(usuario.getContrasena())
                .roles(usuario.getRol().toUpperCase())
                .build();
    }

    // Registrar usuario
    public Long guardarUsuario(RegistroUsuarioDTO dto) {
        return registroService.registrar(dto);
    }

    // Iniciar sesión
    @Transactional(readOnly = true)
    public LoginResponse login(LoginDTO dto) {

        System.out.println("EMAIL RECIBIDO: [" + dto.getEmail() + "]");

        System.out.println("PERFIL ENCONTRADO: " +
                perfilRepository.findByEmailIgnoreCase(dto.getEmail().trim()).isPresent());

        UserDetails usuario;

        try {
            usuario = loadUserByUsername(dto.getEmail().trim());

        } catch (UsernameNotFoundException e) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "No existe un usuario con ese email");
        }

        // Comprobar contraseña
        if (!passwordEncoder.matches(
                dto.getContrasena(), usuario.getPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "La contraseña no coincide");
        }

        // Buscar el perfil del usuario que ha iniciado sesión
        Perfil perfil = perfilRepository
                .findByEmailIgnoreCase(dto.getEmail().trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No se ha encontrado el perfil"));

        // Generar token
        try {
            String token = jwtService.generarToken(usuario);


            return new LoginResponse(
                    token,
                    "Bearer",
                    3600,
                    perfil.getIdPerfil(),
                    perfil.getUsuario().getId()
            );


        } catch (JwtException | IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se ha podido generar el token", e);
        }
    }
}
