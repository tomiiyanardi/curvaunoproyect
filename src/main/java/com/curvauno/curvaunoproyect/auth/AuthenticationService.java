package com.curvauno.curvaunoproyect.auth;

import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.enums.Rol;
import com.curvauno.curvaunoproyect.repositories.UsuarioRepository;
import com.curvauno.curvaunoproyect.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Value("${google.client.id}")
    private String googleClientId;

    private static final String GMAIL_PATTERN = "^[A-Za-z0-9+_.-]+@gmail\\.com$";

    // 1. REGISTRO NORMAL
    public AuthenticationResponse register(RegisterRequest request) {
        validarDatosRegistro(request);

        if (repository.findByEmail(request.getEmail()).isPresent()) {
            throw new RuntimeException("Error: Este correo Gmail ya está registrado.");
        }

        var user = Usuario.builder()
                .nombre(request.getNombre())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .rol(Rol.PILOTO)
                .fechaRegistro(LocalDateTime.now())
                .googleId(null)
                .build();

        // Usamos saveAndFlush para asegurar que el ID esté disponible YA
        user = repository.saveAndFlush(user);

        var jwtToken = jwtService.generateToken(user);

        return construirRespuesta(user, jwtToken);
    }

    // 2. LOGIN NORMAL
    public AuthenticationResponse authenticate(AuthenticationRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );
        } catch (BadCredentialsException e) {
            throw new RuntimeException("Credenciales incorrectas.");
        }

        var user = repository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado."));

        var jwtToken = jwtService.generateToken(user);

        return construirRespuesta(user, jwtToken);
    }

    // 3. LOGIN CON GOOGLE (CORREGIDO)
    public AuthenticationResponse loginConGoogle(GoogleLoginRequest request) {
        try {
            GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), new GsonFactory())
                    .setAudience(Collections.singletonList(googleClientId))
                    .build();

            GoogleIdToken idToken = verifier.verify(request.getToken());

            if (idToken != null) {
                GoogleIdToken.Payload payload = idToken.getPayload();
                String email = payload.getEmail();

                // CORRECCIÓN 1: Obtención robusta del nombre
                String name = (String) payload.get("name");
                if (name == null || name.isEmpty()) {
                    name = (String) payload.get("given_name");
                }
                if (name == null || name.isEmpty()) {
                    // Si Google no manda nombre, usamos lo que está antes del @
                    name = email.split("@")[0];
                }

                String finalName = name; // Variable efectivamente final para el lambda

                Usuario user = repository.findByEmail(email).orElseGet(() -> {
                    // Si no existe, lo creamos
                    Usuario nuevo = Usuario.builder()
                            .nombre(finalName)
                            .email(email)
                            .password(passwordEncoder.encode("GOOGLE_AUTH_" + UUID.randomUUID()))
                            .rol(Rol.PILOTO)
                            .fechaRegistro(LocalDateTime.now())
                            .googleId("SI")
                            .build();
                    // CORRECCIÓN 2: saveAndFlush devuelve la entidad CON EL ID generado
                    return repository.saveAndFlush(nuevo);
                });

                // Si el usuario existía pero venía sin nombre (casos raros antiguos), lo actualizamos
                if (user.getNombre() == null || user.getNombre().equals("Unknown")) {
                    user.setNombre(finalName);
                    user = repository.saveAndFlush(user);
                }

                var jwtToken = jwtService.generateToken(user);

                return construirRespuesta(user, jwtToken);

            } else {
                throw new RuntimeException("Token de Google inválido.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Error Google: " + e.getMessage());
        }
    }

    private void validarDatosRegistro(RegisterRequest req) {
        if (req.getNombre() == null || req.getNombre().trim().length() < 3) {
            throw new RuntimeException("El nombre debe tener al menos 3 letras.");
        }
        if (req.getEmail() == null || !Pattern.compile(GMAIL_PATTERN).matcher(req.getEmail()).matches()) {
            throw new RuntimeException("Solo se permiten correos de @gmail.com");
        }
        if (req.getPassword() == null || req.getPassword().length() < 6) {
            throw new RuntimeException("La contraseña debe tener al menos 6 caracteres.");
        }
    }

    // CORRECCIÓN 3: Aseguramos que el ID vaya en la respuesta
    private AuthenticationResponse construirRespuesta(Usuario user, String jwtToken) {
        return AuthenticationResponse.builder()
                .token(jwtToken)
                .usuario(UsuarioDTO.builder()
                        .id(user.getId()) // <--- ESTO ES VITAL
                        .nombre(user.getNombre())
                        .email(user.getEmail())
                        .rol(user.getRol())
                        .build())
                .build();
    }
}