package com.curvauno.curvaunoproyect;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class CurvaunoproyectApplication {

	public static void main(String[] args) {
		SpringApplication.run(CurvaunoproyectApplication.class, args);
		System.out.println("Aplicación iniciada correctamente.");
	}

}
