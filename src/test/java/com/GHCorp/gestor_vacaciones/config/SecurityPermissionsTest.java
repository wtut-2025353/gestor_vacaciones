package com.GHCorp.gestor_vacaciones.config;

import com.GHCorp.gestor_vacaciones.repository.UsuarioRrhhRepository;
import com.GHCorp.gestor_vacaciones.web.GlobalModelAdvice;
import com.GHCorp.testsupport.SecurityTestEndpoints;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = SecurityTestEndpoints.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = GlobalModelAdvice.class))
@Import({SecurityConfig.class, SecurityTestEndpoints.class})
class SecurityPermissionsTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioRrhhRepository usuarioRrhhRepository;

    @Test
    void rrhhPuedeAccederACuenta() throws Exception {
        mockMvc.perform(get("/cuenta").with(user("rrhh").roles("RRHH")))
                .andExpect(status().isOk())
                .andExpect(content().string("cuenta"));
    }

    @Test
    void rrhhNoPuedeAccederAUsuarios() throws Exception {
        mockMvc.perform(get("/usuarios").with(user("rrhh").roles("RRHH")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminPuedeAccederAUsuarios() throws Exception {
        mockMvc.perform(get("/usuarios").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string("usuarios"));
    }

    @Test
    void usuarioNoAutenticadoEsRedirigidoAlLogin() throws Exception {
        mockMvc.perform(get("/cuenta"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void apiNoAutenticadaDevuelve401() throws Exception {
        mockMvc.perform(get("/api/ping"))
                .andExpect(status().isUnauthorized());
    }
}
