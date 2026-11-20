package com.GHCorp.gestor_vacaciones.repository;

import com.GHCorp.gestor_vacaciones.entity.ComprobanteDoc;
import com.GHCorp.gestor_vacaciones.entity.TipoComprobante;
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
public interface ComprobanteRepository
        extends JpaRepository<ComprobanteDoc, Long>, JpaSpecificationExecutor<ComprobanteDoc> {

    Optional<ComprobanteDoc> findByCodigoVerificacion(String codigoVerificacion);

    boolean existsByCodigoVerificacion(String codigoVerificacion);

    @EntityGraph(attributePaths = {"empleado.empresa", "empleado.departamento", "vacacionRegistro"})
    List<ComprobanteDoc> findAllByOrderByFechaEmisionDesc();

    @EntityGraph(attributePaths = {"empleado.empresa", "empleado.departamento", "vacacionRegistro"})
    List<ComprobanteDoc> findByEmpleadoIdOrderByFechaEmisionDesc(Long empleadoId);

    @EntityGraph(attributePaths = {"empleado.empresa", "empleado.departamento",
            "vacacionRegistro", "vacacionRegistro.empleado"})
    List<ComprobanteDoc> findByVacacionRegistroId(Long vacacionRegistroId);

    List<ComprobanteDoc> findByTipoAndAnuladoFalseOrderByFechaEmisionDesc(TipoComprobante tipo);

    long countByAnuladoFalse();

    @EntityGraph(attributePaths = {"empleado.empresa", "empleado.departamento", "vacacionRegistro"})
    Optional<ComprobanteDoc> findById(Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from ComprobanteDoc c where c.empleado.id = :empleadoId")
    void deleteByEmpleadoId(@Param("empleadoId") Long empleadoId);
}
