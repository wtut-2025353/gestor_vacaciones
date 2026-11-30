package com.GHCorp.gestor_vacaciones;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableCaching
public class GestorVacacionesApplication {

	public static void main(String[] args) {
		SpringApplication.run(GestorVacacionesApplication.class, args);
	}

	@Bean
	public CacheManager cacheManager() {
		return new ConcurrentMapCacheManager(
				"colaboradores",
				"empresas",
				"departamentos",
				"totalActivos",
				"totalDocumentos",
				"usuarioSesion"
		);
	}

}