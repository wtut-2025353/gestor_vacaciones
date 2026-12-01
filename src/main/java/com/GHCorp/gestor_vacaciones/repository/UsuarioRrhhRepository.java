package com.GHCorp.gestor_vacaciones.repository;

import com.GHCorp.gestor_vacaciones.entity.UsuarioRrhh;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRrhhRepository extends JpaRepository<UsuarioRrhh, Long>, JpaSpecificationExecutor<UsuarioRrhh> {

    Optional<UsuarioRrhh> findByCorreoAndActivoTrue(String correo);

    Optional<UsuarioRrhh> findByCorreo(String correo);

    @Cacheable("usuarioSesion")
    Optional<UsuarioRrhh> findByCorreoIgnoreCase(String correo);

    List<UsuarioRrhh> findByActivoTrueOrderByNombreCompletoAsc();

    List<UsuarioRrhh> findAllByOrderByNombreCompletoAsc();

    Optional<UsuarioRrhh> findFirstByActivoTrueOrderByNombreCompletoAsc();

    Optional<UsuarioRrhh> findFirstByOrderByIdAsc();

    boolean existsByCorreoIgnoreCase(String correo);
}
