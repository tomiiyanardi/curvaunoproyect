package com.curvauno.curvaunoproyect;

import com.curvauno.curvaunoproyect.entities.*;
import com.curvauno.curvaunoproyect.enums.Rol;
import com.curvauno.curvaunoproyect.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Component
public class DataLoader implements CommandLineRunner {

    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private SimuladorRepository simuladorRepository;
    @Autowired private ButacaRepository butacaRepository;
    @Autowired private ConfiguracionRepository configuracionRepository;
    @Autowired private HorarioAtencionRepository horarioRepository;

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

        // 2. Crear un Simulador
        Simulador sim1 = new Simulador();
        sim1.setNombre("Simulador F1 - Red Bull");
        sim1.setDescripcion("Simulador con movimiento 3 ejes");
        if (simuladorRepository.count() == 0) {
            sim1 = simuladorRepository.save(sim1); // Guardamos y recuperamos para tener el ID
        }

        // 3. Crear Butacas para ese simulador
        if (butacaRepository.count() == 0) {
            Butaca b1 = new Butaca();
            b1.setNombre("Butaca 1");
            b1.setActivo(true);
            butacaRepository.save(b1);
        }

        // 4. Crear un Usuario (Piloto)
        if (usuarioRepository.count() == 0) {
            Usuario usuario = new Usuario();
            usuario.setNombre("Juan Piloto");
            usuario.setEmail("juan@test.com");
            usuario.setRol(Rol.PILOTO);
            usuario.setGoogleId("12345");
            usuarioRepository.save(usuario);
        }

        System.out.println("--- DATOS CARGADOS EXITOSAMENTE ---");
    }
}