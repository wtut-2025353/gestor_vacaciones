package com.GHCorp.gestor_vacaciones.service;

import com.GHCorp.gestor_vacaciones.entity.Empresa;
import com.GHCorp.gestor_vacaciones.entity.UsuarioRrhh;
import com.GHCorp.gestor_vacaciones.repository.EmpresaRepository;
import com.GHCorp.gestor_vacaciones.repository.UsuarioRrhhRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRrhhRepository usuarioRepository;

    @Mock
    private EmpresaRepository empresaRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioService usuarioService;

    @Test
    void crearUsuarioNormalizaCorreoYEncriptaPassword() {
        when(usuarioRepository.existsByCorreoIgnoreCase("ana@empresa.com")).thenReturn(false);
        when(passwordEncoder.encode("secreta1")).thenReturn("$2a$10$hash");
        when(usuarioRepository.save(any(UsuarioRrhh.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioRrhh creado = usuarioService.crear("Ana López", "  ANA@Empresa.com ", "secreta1", "RRHH");

        assertEquals("ana@empresa.com", creado.getCorreo());
        assertEquals("$2a$10$hash", creado.getPasswordHash());
        assertEquals("RRHH", creado.getRol());
        assertFalse(creado.isAdmin());
    }

    @Test
    void noPermiteDesactivarseASiMismo() {
        UsuarioRrhh admin = UsuarioRrhh.builder()
                .id(1L)
                .correo("admin@empresa.com")
                .activo(true)
                .rol("ADMIN")
                .build();
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThrows(IllegalArgumentException.class,
                () -> usuarioService.cambiarEstado(1L, false, "admin@empresa.com"));
    }

    @Test
    void cambiarMiPasswordValidaClaveActualYActualizaHash() {
        UsuarioRrhh user = UsuarioRrhh.builder()
                .id(2L)
                .correo("rrhh@empresa.com")
                .passwordHash("oldHash")
                .build();
        when(usuarioRepository.findByCorreoIgnoreCase("rrhh@empresa.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("claveActual", "oldHash")).thenReturn(true);
        when(passwordEncoder.encode("nuevaClave1")).thenReturn("newHash");

        usuarioService.cambiarMiPassword("rrhh@empresa.com", "claveActual", "nuevaClave1", "nuevaClave1");

        assertEquals("newHash", user.getPasswordHash());
        verify(usuarioRepository).save(user);
    }

    @Test
    void cambiarMiPasswordRechazaClaveActualIncorrecta() {
        UsuarioRrhh user = UsuarioRrhh.builder()
                .id(2L)
                .correo("rrhh@empresa.com")
                .passwordHash("oldHash")
                .build();
        when(usuarioRepository.findByCorreoIgnoreCase("rrhh@empresa.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("equivocada", "oldHash")).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> usuarioService.cambiarMiPassword("rrhh@empresa.com", "equivocada", "nuevaClave1", "nuevaClave1"));
    }

    @Test
    void crearEmpresaNormalizaEspaciosYRechazaDuplicados() {
        when(empresaRepository.existsByNombreIgnoreCase("Clarion")).thenReturn(false);
        when(empresaRepository.save(any(Empresa.class))).thenAnswer(inv -> inv.getArgument(0));

        Empresa creada = usuarioService.crearEmpresa("  Clarion  ");
        assertEquals("Clarion", creada.getNombre());

        when(empresaRepository.existsByNombreIgnoreCase("Clarion")).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> usuarioService.crearEmpresa("Clarion"));
    }

    @Test
    void cambiarRolPromueveYProtegeCuentaPropia() {
        UsuarioRrhh otro = UsuarioRrhh.builder()
                .id(3L)
                .correo("otro@empresa.com")
                .rol("RRHH")
                .build();
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(otro));

        usuarioService.cambiarRol(3L, "ADMIN", "admin@empresa.com");
        assertEquals("ADMIN", otro.getRol());

        assertThrows(IllegalArgumentException.class,
                () -> usuarioService.cambiarRol(3L, "RRHH", "otro@empresa.com"));
    }
}
