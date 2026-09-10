package com.curvauno.curvaunoproyect;

import com.curvauno.curvaunoproyect.entities.*;
import com.curvauno.curvaunoproyect.enums.Rol;
import com.curvauno.curvaunoproyect.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class DataLoader implements CommandLineRunner {

    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private ButacaRepository butacaRepository;
    @Autowired
    private ConfiguracionRepository configuracionRepository;
    @Autowired
    private HorarioDiaRepository horarioDiaRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    // Lee la variable de entorno de Railway. Si no existe, usa "admin123" por
    // seguridad en local.
    @Value("${ADMIN_PASSWORD:admin123}")
    private String adminPassword;

    @Override
    public void run(String... args) throws Exception {
        System.out.println("--- INICIANDO CARGA DE DATOS MAESTROS ---");

        // 1. CONFIGURACIÓN INICIAL (Precios Normales y VIP)
        if (configuracionRepository.count() == 0) {
            Configuracion config = new Configuracion();
            // Precios Normales
            config.setPrecioPorHoraBase(new BigDecimal("8000.00"));
            config.setMontoSeniaPorButaca(new BigDecimal("4000.00"));
            // Precios VIP por defecto
            config.setPrecioPorHoraVip(new BigDecimal("10000.00"));
            config.setMontoSeniaVip(new BigDecimal("5000.00"));

            configuracionRepository.save(config);
            System.out.println(">>> Configuración inicial con precios VIP creada.");
        }

        // 2. INVENTARIO (6 Butacas Normales + 2 VIPs)
        if (butacaRepository.count() == 0) {
            System.out.println(">>> Creando flota de 6 simuladores normales y 2 VIPs...");

            // Creación de 6 Simuladores Normales
            for (int i = 1; i <= 5; i++) {
                Butaca b = new Butaca();
                b.setNombre("Simulador " + i);
                b.setActivo(true);
                b.setEsVip(false); // Normal
                butacaRepository.save(b);
            }

            // Creación de 2 Simuladores VIP (Moza)
            for (int i = 1; i <= 3; i++) {
                Butaca bVip = new Butaca();
                bVip.setNombre("Simulador VIP (Moza) " + i);
                bVip.setActivo(true);
                bVip.setEsVip(true); // VIP
                butacaRepository.save(bVip);
            }
        }

        // 3. USUARIO ADMIN (Seguro)
        // Buscamos si ya existe
        Usuario admin = usuarioRepository.findByEmail("admin@curvauno.com").orElse(null);

        if (admin == null) {
            // Si no existe, lo creamos
            admin = new Usuario();
            admin.setNombre("Administrador");
            admin.setEmail("admin@curvauno.com");
            admin.setRol(Rol.ADMIN);
            admin.setPassword(passwordEncoder.encode(adminPassword)); // Pass desde Variable de Entorno
            usuarioRepository.save(admin);
            System.out.println(">>> ADMIN CREADO con password segura.");
        } else {
            // Si ya existe, actualizamos la password (por si la cambiaste en Railway)
            admin.setPassword(passwordEncoder.encode(adminPassword));
            usuarioRepository.save(admin);
            System.out.println(">>> ADMIN DETECTADO: Contraseña sincronizada con variable de entorno.");
        }

        // 4. HORARIOS SEMANALES (Calendario base)
        if (horarioDiaRepository.count() == 0) {
            String[] dias = { "LUNES", "MARTES", "MIERCOLES", "JUEVES", "VIERNES", "SABADO", "DOMINGO" };

            for (int i = 0; i < dias.length; i++) {
                HorarioDia h = new HorarioDia();
                h.setDiaSemana(dias[i]);
                int diaNumero = i + 1; // 1=Lunes, 7=Domingo
                h.setDiaNumero(diaNumero);

                // Configuración por defecto (Luego editable desde el Panel Admin)
                if (diaNumero == 1) { // Lunes cerrado
                    h.setAbierto(false);
                    h.setHoraApertura("00:00");
                    h.setHoraCierre("00:00");
                } else if (diaNumero >= 2 && diaNumero <= 4) { // Mar-Jue
                    h.setAbierto(true);
                    h.setHoraApertura("19:00");
                    h.setHoraCierre("23:00");
                } else if (diaNumero >= 5 && diaNumero <= 6) { // Vie-Sab
                    h.setAbierto(true);
                    h.setHoraApertura("18:00");
                    h.setHoraCierre("00:00");
                } else if (diaNumero == 7) { // Domingo
                    h.setAbierto(true);
                    h.setHoraApertura("16:00");
                    h.setHoraCierre("23:00");
                }

                horarioDiaRepository.save(h);
            }
            System.out.println(">>> CALENDARIO SEMANAL INICIALIZADO");
        }

        System.out.println("--- SISTEMA LISTO PARA PRODUCCIÓN ---");
    }
}