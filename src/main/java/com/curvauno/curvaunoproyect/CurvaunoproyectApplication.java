package com.curvauno.curvaunoproyect;

import jakarta.annotation.PostConstruct; // <--- IMPORTANTE
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone; // <--- IMPORTANTE

@EnableScheduling
@SpringBootApplication
public class CurvaunoproyectApplication {

	public static void main(String[] args) {
		SpringApplication.run(CurvaunoproyectApplication.class, args);
		System.out.println("Aplicación iniciada correctamente.");
	}

	// --- ESTO SOLUCIONA EL ERROR "RESERVAR EN EL PASADO" ---
	@PostConstruct
	public void init() {
		// Forzamos al servidor a trabajar con hora Argentina, sin importar dónde esté alojado física y virtualmente.
		TimeZone.setDefault(TimeZone.getTimeZone("America/Argentina/Buenos_Aires"));
		System.out.println("Hora del servidor configurada a: " + new java.util.Date());
	}
}