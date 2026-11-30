package com.GHCorp.gestor_vacaciones;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class GestorVacacionesApplication {

	public static void main(String[] args) {
		SpringApplication.run(GestorVacacionesApplication.class, args);
	}
	
}