package com.curvauno.curvaunoproyect.auth;

import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.enums.Rol;
import com.curvauno.curvaunoproyect.repositories.UsuarioRepository;
import com.curvauno.curvaunoproyect.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    // --- CAMBIO AQUÍ: REGEX ESTRICTO PARA GMAIL ---
    // Explicación: ^[a-z0-9] inicia con letras/nums, puede tener puntos, y DEBE terminar en @gmail.com
    private static final String GMAIL_PATTERN = "^[A-Za-z0-9+_.-]+@gmail\\.com$";

    public AuthenticationResponse register(RegisterRequest request) {

        // 1. VALIDAR DATOS
        validarDatosRegistro(request);

        // 2. VERIFICAR DUPLICADOS
        if (repository.findByEmail(request.getEmail()).isPresent()) {
            throw new RuntimeException("Error: Este correo Gmail ya está registrado.");
        }

        // 3. CREAR USUARIO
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

    private void validarDatosRegistro(RegisterRequest req) {
        if (req.getNombre() == null || req.getNombre().trim().length() < 3) {
            throw new RuntimeException("El nombre debe tener al menos 3 letras.");
        }

        // VALIDACIÓN GMAIL
        if (req.getEmail() == null || !Pattern.compile(GMAIL_PATTERN).matcher(req.getEmail()).matches()) {
            throw new RuntimeException("Solo se permiten correos de @gmail.com");
        }

        if (req.getPassword() == null || req.getPassword().length() < 6) {
            throw new RuntimeException("La contraseña debe tener al menos 6 caracteres.");
        }
    }
}