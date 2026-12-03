package com.GHCorp.gestor_vacaciones.service;

import com.GHCorp.gestor_vacaciones.entity.Empresa;
import com.GHCorp.gestor_vacaciones.entity.UsuarioRrhh;
import com.GHCorp.gestor_vacaciones.repository.EmpresaRepository;
import com.GHCorp.gestor_vacaciones.repository.UsuarioRrhhRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRrhhRepository usuarioRepository;
    private final EmpresaRepository empresaRepository;
    private final PasswordEncoder passwordEncoder;

    public List<UsuarioRrhh> listarTodos() {
        return usuarioRepository.findAllByOrderByNombreCompletoAsc();
    }

    public List<Empresa> listarEmpresas() {
        return empresaRepository.findAllByOrderByNombreAsc();
    }

    @Transactional
    @CacheEvict(value = "empresas", allEntries = true)
    public Empresa crearEmpresa(String nombre) {
        String limpio = nombre == null ? "" : nombre.trim().replaceAll("\\s+", " ");
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("El nombre de la empresa es obligatorio.");
        }
        if (empresaRepository.existsByNombreIgnoreCase(limpio)) {
            throw new IllegalArgumentException("Ya existe una empresa registrada con el nombre " + limpio);
        }
        return empresaRepository.save(Empresa.builder()
                .nombre(limpio)
                .activa(true)
                .build());
    }

    @Transactional
    @CacheEvict(value = {"empresas", "colaboradores"}, allEntries = true)
    public void renombrarEmpresa(Long id, String nuevoNombre) {
        String limpio = nuevoNombre == null ? "" : nuevoNombre.trim().replaceAll("\\s+", " ");
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("El nombre de la empresa es obligatorio.");
        }
        Empresa empresa = empresaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Empresa no encontrada."));
        empresaRepository.findByNombreIgnoreCase(limpio)
                .filter(otra -> !otra.getId().equals(id))
                .ifPresent(otra -> {
                    throw new IllegalArgumentException("Ya existe otra empresa con el nombre " + limpio);
                });
        empresa.setNombre(limpio);
        empresaRepository.save(empresa);
    }

    @Transactional
    @CacheEvict(value = "empresas", allEntries = true)
    public void cambiarEstadoEmpresa(Long id, boolean activa) {
        Empresa empresa = empresaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Empresa no encontrada."));
        empresa.setActiva(activa);
        empresaRepository.save(empresa);
    }

    @Transactional
    @CacheEvict(value = "usuarioSesion", allEntries = true)
    public UsuarioRrhh crear(String nombreCompleto, String correo, String password, String rol) {
        if (nombreCompleto == null || nombreCompleto.isBlank()) {
            throw new IllegalArgumentException("El nombre completo es obligatorio.");
        }
        if (correo == null || correo.isBlank()) {
            throw new IllegalArgumentException("El correo es obligatorio.");
        }
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 6 caracteres.");
        }

        String correoLimpio = correo.trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByCorreoIgnoreCase(correoLimpio)) {
            throw new IllegalArgumentException("Ya existe una cuenta registrada con el correo " + correoLimpio);
        }

        String rolFinal = "ADMIN".equalsIgnoreCase(rol) ? "ADMIN" : "RRHH";
        UsuarioRrhh usuario = UsuarioRrhh.builder()
                .nombreCompleto(nombreCompleto.trim())
                .correo(correoLimpio)
                .passwordHash(passwordEncoder.encode(password))
                .rol(rolFinal)
                .activo(true)
                .build();
        return usuarioRepository.save(usuario);
    }

    @Transactional
    @CacheEvict(value = "usuarioSesion", allEntries = true)
    public void cambiarEstado(Long id, boolean activo, String correoSesion) {
        UsuarioRrhh usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
        if (!activo && correoSesion != null && usuario.getCorreo().equalsIgnoreCase(correoSesion)) {
            throw new IllegalArgumentException("No puedes desactivar tu propia cuenta mientras tienes sesión iniciada.");
        }
        usuario.setActivo(activo);
        usuarioRepository.save(usuario);
    }

    @Transactional
    @CacheEvict(value = "usuarioSesion", allEntries = true)
    public void cambiarRol(Long id, String rol, String correoSesion) {
        UsuarioRrhh usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
        String rolFinal = "ADMIN".equalsIgnoreCase(rol) ? "ADMIN" : "RRHH";
        if (!"ADMIN".equals(rolFinal) && correoSesion != null && usuario.getCorreo().equalsIgnoreCase(correoSesion)) {
            throw new IllegalArgumentException("No puedes quitarte el rol ADMIN a tu propia cuenta mientras tienes sesión iniciada.");
        }
        usuario.setRol(rolFinal);
        usuarioRepository.save(usuario);
    }

    @Transactional
    @CacheEvict(value = "usuarioSesion", allEntries = true)
    public void restablecerPassword(Long id, String nuevaPassword) {
        if (nuevaPassword == null || nuevaPassword.length() < 6) {
            throw new IllegalArgumentException("La nueva contraseña debe tener al menos 6 caracteres.");
        }
        UsuarioRrhh usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
        usuario.setPasswordHash(passwordEncoder.encode(nuevaPassword));
        usuarioRepository.save(usuario);
    }

    @Transactional
    @CacheEvict(value = "usuarioSesion", allEntries = true)
    public void cambiarMiPassword(String correoSesion, String passwordActual, String nuevaPassword, String confirmacion) {
        if (correoSesion == null || correoSesion.isBlank()) {
            throw new IllegalArgumentException("No hay una sesión activa válida.");
        }
        if (passwordActual == null || passwordActual.isBlank()) {
            throw new IllegalArgumentException("Ingresa tu contraseña actual.");
        }
        if (nuevaPassword == null || nuevaPassword.length() < 6) {
            throw new IllegalArgumentException("La nueva contraseña debe tener al menos 6 caracteres.");
        }
        if (!nuevaPassword.equals(confirmacion)) {
            throw new IllegalArgumentException("La confirmación de contraseña no coincide.");
        }

        UsuarioRrhh usuario = usuarioRepository.findByCorreoIgnoreCase(correoSesion)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró tu cuenta de usuario."));
        if (!passwordEncoder.matches(passwordActual, usuario.getPasswordHash())) {
            throw new IllegalArgumentException("La contraseña actual es incorrecta.");
        }

        usuario.setPasswordHash(passwordEncoder.encode(nuevaPassword));
        usuarioRepository.save(usuario);
    }
}
