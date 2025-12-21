package com.curvauno.curvaunoproyect.auth;

import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.enums.Rol;
import com.curvauno.curvaunoproyect.repositories.UsuarioRepository;
import com.curvauno.curvaunoproyect.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value; // <--- Importante para leer el ID de Google
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

// --- IMPORTS PARA GOOGLE ---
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

    // Leemos el Client ID desde application.properties (que a su vez lo lee de Railway/Vercel)
    @Value("${google.client.id}")
    private String googleClientId;

    // REGEX ESTRICTO PARA GMAIL
    private static final String GMAIL_PATTERN = "^[A-Za-z0-9+_.-]+@gmail\\.com$";

    // --------------------------------------------------------------------------------
    // 1. REGISTRO NORMAL (EMAIL/PASS)
    // --------------------------------------------------------------------------------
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

        repository.save(user);
        var jwtToken = jwtService.generateToken(user);

        return construirRespuesta(user, jwtToken);
    }

    // --------------------------------------------------------------------------------
    // 2. LOGIN NORMAL (EMAIL/PASS)
    // --------------------------------------------------------------------------------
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

    // --------------------------------------------------------------------------------
    // 3. LOGIN CON GOOGLE (NUEVO)
    // --------------------------------------------------------------------------------
    public AuthenticationResponse loginConGoogle(GoogleLoginRequest request) {
        try {
            // A. Configurar el verificador con las librerías de Google
            GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), new GsonFactory())
                    .setAudience(Collections.singletonList(googleClientId))
                    .build();

            // B. Verificar el token que envió el Frontend
            GoogleIdToken idToken = verifier.verify(request.getToken());

            if (idToken != null) {
                GoogleIdToken.Payload payload = idToken.getPayload();

                String email = payload.getEmail();
                String name = (String) payload.get("name");

                // C. Buscar si el usuario ya existe, si no, lo creamos (Registro Automático)
                Usuario user = repository.findByEmail(email).orElseGet(() -> {
                    Usuario nuevo = Usuario.builder()
                            .nombre(name)
                            .email(email)
                            // Generamos una contraseña segura aleatoria (ya que entra por Google)
                            .password(passwordEncoder.encode("GOOGLE_AUTH_" + UUID.randomUUID()))
                            .rol(Rol.PILOTO)
                            .fechaRegistro(LocalDateTime.now())
                            .googleId("SI") // Marcamos que viene de Google
                            .build();
                    return repository.save(nuevo);
                });

                // D. Generamos el Token JWT propio de Curva Uno
                var jwtToken = jwtService.generateToken(user);

                return construirRespuesta(user, jwtToken);

            } else {
                throw new RuntimeException("Token de Google inválido o expirado.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Error en autenticación con Google: " + e.getMessage());
        }
    }

    // --------------------------------------------------------------------------------
    // MÉTODOS AUXILIARES
    // --------------------------------------------------------------------------------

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

    // Método helper para no repetir código de respuesta
    private AuthenticationResponse construirRespuesta(Usuario user, String jwtToken) {
        return AuthenticationResponse.builder()
                .token(jwtToken)
                .usuario(UsuarioDTO.builder()
                        .id(user.getId())
                        .nombre(user.getNombre())
                        .email(user.getEmail())
                        .rol(user.getRol())
                        .build())
                .build();
    }
}