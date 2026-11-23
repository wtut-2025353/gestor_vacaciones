package com.GHCorp.gestor_vacaciones.repository;

import com.GHCorp.gestor_vacaciones.entity.Anulacion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AnulacionRepository extends JpaRepository<Anulacion, Long>, JpaSpecificationExecutor<Anulacion> {

    @EntityGraph(attributePaths = {"vacacionRegistro", "usuarioAnulo"})
    Optional<Anulacion> findByVacacionRegistroId(Long vacacionRegistroId);

    boolean existsByVacacionRegistroId(Long vacacionRegistroId);

    @EntityGraph(attributePaths = {"vacacionRegistro", "usuarioAnulo"})
    List<Anulacion> findByVacacionRegistroEmpleadoIdOrderByFechaAnulacionDesc(Long empleadoId);

    @EntityGraph(attributePaths = {"vacacionRegistro", "usuarioAnulo"})
    List<Anulacion> findByVacacionRegistroIdIn(java.util.Collection<Long> vacacionRegistroIds);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from Anulacion a where a.vacacionRegistro.empleado.id = :empleadoId")
    void deleteByEmpleadoId(@Param("empleadoId") Long empleadoId);
}
