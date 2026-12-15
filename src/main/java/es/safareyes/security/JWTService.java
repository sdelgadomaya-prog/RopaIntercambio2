package es.safareyes.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

@Service
public class JWTService {

    private final JwtEncoder codificador;
    private final JwtDecoder decodificador;
    private final long minutos;
    private final String emisor;

    public JWTService(
            @Value("${jwt.secreto}") String secreto,
            @Value("${jwt.minutos}") long minutos,
            @Value("${jwt.emisor}") String emisor) {

        byte[] bytes = Base64.getDecoder().decode(secreto);

        if (bytes.length < 32) {
            throw new IllegalArgumentException(
                    "La clave JWT debe tener al menos 32 bytes");
        }

        SecretKey clave =
                new SecretKeySpec(bytes, "HmacSHA256");

        // CODIFICADOR
        this.codificador = new NimbusJwtEncoder(
                new ImmutableSecret<>(clave));

        // DECODIFICADOR
        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withSecretKey(clave)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        // Validar también el emisor
        decoder.setJwtValidator(
                JwtValidators.createDefaultWithIssuer(emisor));

        this.decodificador = decoder;

        this.minutos = minutos;
        this.emisor = emisor;
    }

    // GENERAR TOKEN
    public String generarToken(UserDetails usuario) {

        Instant ahora = Instant.now();

        JwtClaimsSet contenido = JwtClaimsSet.builder()
                .issuer(emisor)
                .subject(usuario.getUsername())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(
                        minutos, ChronoUnit.MINUTES))
                .claim("roles", usuario.getAuthorities()
                        .stream()
                        .map(a -> a.getAuthority())
                        .toList())
                .build();

        JwsHeader cabecera = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return codificador.encode(
                JwtEncoderParameters.from(
                        cabecera, contenido)
        ).getTokenValue();
    }

    // VALIDAR TOKEN
    public Jwt validar(String token) {
        return decodificador.decode(token);
    }
}
