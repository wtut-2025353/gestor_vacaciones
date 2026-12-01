package com.GHCorp.gestor_vacaciones.config;

import com.GHCorp.gestor_vacaciones.repository.UsuarioRrhhRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.session.HttpSessionEventPublisher;

import java.io.IOException;

/**
 * Seguridad del sistema.
 * Los usuarios se cargan desde la tabla {@code usuarios_rrhh}.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final LoginUrlAuthenticationEntryPoint LOGIN_ENTRY_POINT =
            new LoginUrlAuthenticationEntryPoint("/login");

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        CookieCsrfTokenRepository csrfRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfRepository.setCookiePath("/");

        CsrfTokenRequestAttributeHandler csrfRequestHandler = new CsrfTokenRequestAttributeHandler();

        http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfRepository)
                        .csrfTokenRequestHandler(csrfRequestHandler))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/fonts/**",
                                "/favicon.ico", "/error")
                        .permitAll()
                        .requestMatchers("/login").permitAll()
                        .requestMatchers("/usuarios/**").hasRole("ADMIN")
                        .requestMatchers("/api/**").hasRole("RRHH")
                        .anyRequest().hasRole("RRHH"))
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/dashboard", true)
                        .failureUrl("/login?error")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID", "XSRF-TOKEN")
                        .permitAll())
                .sessionManagement(session -> {
                    session.sessionFixation(fixation -> fixation.migrateSession());
                    session.maximumSessions(2)
                            .maxSessionsPreventsLogin(false)
                            .expiredUrl("/login?expired");
                })
                .headers(headers -> headers
                        .frameOptions(frame -> frame.sameOrigin())
                        .contentTypeOptions(Customizer.withDefaults())
                        .referrerPolicy(referrer -> referrer.policy(
                                ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                        // Las páginas con datos de RRHH nunca deben quedar en caché.
                        // Los recursos estáticos sí pueden cachearse en el navegador.
                        .cacheControl(cache -> cache.disable())
                        .addHeaderWriter((request, response) -> {
                            String path = request.getRequestURI();
                            boolean estatico = path.startsWith("/css/")
                                    || path.startsWith("/js/")
                                    || path.startsWith("/images/")
                                    || path.startsWith("/fonts/");
                            if (!estatico) {
                                response.setHeader("Cache-Control",
                                        "no-store, no-cache, must-revalidate, max-age=0");
                                response.setHeader("Pragma", "no-cache");
                            }
                        }))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(apiAwareAuthenticationEntryPoint())
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            if (esApi(request)) {
                                escribirErrorJson(response, HttpStatus.FORBIDDEN,
                                        "No tienes autorización para realizar esta operación.");
                                return;
                            }
                            response.sendRedirect(request.getContextPath() + "/login?expired");
                        }));

        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(UsuarioRrhhRepository usuarioRrhhRepository) {
        return correo -> usuarioRrhhRepository.findByCorreoAndActivoTrue(correo)
                .map(usuario -> {
                    String[] roles = usuario.isAdmin() ? new String[]{"RRHH", "ADMIN"} : new String[]{"RRHH"};
                    return User.withUsername(usuario.getCorreo())
                            .password(usuario.getPasswordHash())
                            .roles(roles)
                            .build();
                })
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Usuario de RRHH no encontrado o inactivo: " + correo));
    }

    //Necesario para que Spring Security elimine las sesiones expiradas del registro. 
    @Bean
    HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    
        // Las llamadas a la API reciben un 401 JSON; las páginas redirigen al login.
    private static AuthenticationEntryPoint apiAwareAuthenticationEntryPoint() {
        return (request, response, authException) -> {
            if (esApi(request)) {
                escribirErrorJson(response, HttpStatus.UNAUTHORIZED,
                        "Tu sesión expiró o no está autenticada.");
                return;
            }
            LOGIN_ENTRY_POINT.commence(request, response, authException);
        };
    }

    private static boolean esApi(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri != null && uri.startsWith(request.getContextPath() + "/api/");
    }

    private static void escribirErrorJson(HttpServletResponse response, HttpStatus status,
                                          String mensaje) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"ok\":false,\"error\":\"" + mensaje.replace("\"", "\\\"") + "\"}");
    }
}
