package com.GHCorp.gestor_vacaciones.config;

import com.GHCorp.gestor_vacaciones.repository.UsuarioRrhhRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Seguridad del sistema.
 *
 * Los usuarios se cargan desde la tabla {@code usuarios_rrhh}. Las contraseñas
 * se
 * almacenan con BCrypt y se comparan mediante {@link PasswordEncoder}.
 *
 * Usuario inicial creado por {@link DataInitializer}:
 * correo: lucia.mendoza@dhic.com
 * clave: dhic2026
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

        @Bean
        SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
                http
                                .csrf(csrf -> csrf
                                                .ignoringRequestMatchers("/api/**"))
                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers("/css/**", "/js/**", "/images/**", "/fonts/**",
                                                                "/favicon.ico", "/error")
                                                .permitAll()
                                                .requestMatchers("/login").permitAll()
                                                .anyRequest().authenticated())
                                .formLogin(form -> form
                                                .loginPage("/login")
                                                .defaultSuccessUrl("/dashboard", true)
                                                .failureUrl("/login?error")
                                                .permitAll())
                                .logout(logout -> logout
                                                .logoutUrl("/logout")
                                                .logoutSuccessUrl("/login?logout")
                                                .permitAll());
                return http.build();
        }

        @Bean
        PasswordEncoder passwordEncoder() {
                return new BCryptPasswordEncoder();
        }

        @Bean
        UserDetailsService userDetailsService(UsuarioRrhhRepository usuarioRrhhRepository) {
                return correo -> usuarioRrhhRepository.findByCorreoAndActivoTrue(correo)
                                .map(usuario -> User.withUsername(usuario.getCorreo())
                                                .password(usuario.getPasswordHash())
                                                .roles("RRHH")
                                                .build())
                                .orElseThrow(() -> new UsernameNotFoundException(
                                                "Usuario de RRHH no encontrado o inactivo: " + correo));
        }
}
