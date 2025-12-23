package com.curvauno.curvaunoproyect;

import com.curvauno.curvaunoproyect.entities.*;
import com.curvauno.curvaunoproyect.enums.Rol;
import com.curvauno.curvaunoproyect.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class DataLoader implements CommandLineRunner {

    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private SimuladorRepository simuladorRepository;
    @Autowired private ButacaRepository butacaRepository;
    @Autowired private ConfiguracionRepository configuracionRepository;

    // --- AGREGAMOS EL REPOSITORIO DE HORARIOS SEMANALES ---
    @Autowired private HorarioDiaRepository horarioDiaRepository;

    @Autowired private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        System.out.println("--- CARGANDO DATOS DE PRUEBA ---");

        // 1. Crear Configuración Base
        if (configuracionRepository.count() == 0) {
            Configuracion config = new Configuracion();
            config.setPrecioPorHoraBase(new BigDecimal("5000.00"));
            config.setMontoSeniaPorButaca(new BigDecimal("2000.00"));
            configuracionRepository.save(config);
        }

        // 2. Crear un Simulador (Entidad Padre si la usas)
        Simulador sim1 = new Simulador();
        if (simuladorRepository.count() == 0) {
            sim1.setNombre("Simulador F1 - Red Bull");
            sim1.setDescripcion("Simulador con movimiento 3 ejes");
            sim1 = simuladorRepository.save(sim1);
        }

        // 3. Crear LAS 6 BUTACAS
        if (butacaRepository.count() == 0) {
            System.out.println("Creando 6 simuladores...");
            for (int i = 1; i <= 6; i++) {
                Butaca b = new Butaca();
                b.setNombre("Simulador " + i);
                b.setActivo(true);
                butacaRepository.save(b);
            }
        }

        // 4. Crear un Usuario (Piloto)
        if (usuarioRepository.count() == 0) {
            Usuario usuario = new Usuario();
            usuario.setNombre("Juan Piloto");
            usuario.setEmail("juan@test.com");
            usuario.setRol(Rol.PILOTO);
            usuario.setGoogleId("12345");
            usuario.setPassword(passwordEncoder.encode("123456")); // Pass genérica por si acaso
            usuarioRepository.save(usuario);
        }

        // 5. Usuario ADMIN
        if (usuarioRepository.findByEmail("admin@curvauno.com").isEmpty()) {
            Usuario admin = new Usuario();
            admin.setNombre("Admin Principal");
            admin.setEmail("admin@curvauno.com");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setRol(Rol.ADMIN);
            usuarioRepository.save(admin);
            System.out.println(">>> USUARIO ADMIN CREADO: admin@curvauno.com");
        }

        // 6. CREAR HORARIOS SEMANALES (Si no existen)
        if (horarioDiaRepository.count() == 0) {
            String[] dias = {"LUNES", "MARTES", "MIERCOLES", "JUEVES", "VIERNES", "SABADO", "DOMINGO"};

            for (int i = 0; i < dias.length; i++) {
                HorarioDia h = new HorarioDia();
                h.setDiaSemana(dias[i]);
                int diaNumero = i + 1;
                h.setDiaNumero(diaNumero);

                if (diaNumero == 1) {
                    h.setAbierto(false);
                    h.setHoraApertura("00:00");
                    h.setHoraCierre("00:00");
                }
                else if (diaNumero >= 2 && diaNumero <= 4) {
                    h.setAbierto(true);
                    h.setHoraApertura("19:00");
                    h.setHoraCierre("23:00");
                }
                else if (diaNumero >= 5 && diaNumero <= 6) {
                    h.setAbierto(true);
                    h.setHoraApertura("18:00");
                    h.setHoraCierre("00:00");
                }
                else if (diaNumero == 7) {
                    h.setAbierto(true);
                    h.setHoraApertura("16:00");
                    h.setHoraCierre("23:00");
                }

                horarioDiaRepository.save(h);
            }
            System.out.println(">>> HORARIOS SEMANALES INICIALIZADOS CORRECTAMENTE");
        }

        System.out.println("--- DATOS CARGADOS EXITOSAMENTE ---");
    }
}