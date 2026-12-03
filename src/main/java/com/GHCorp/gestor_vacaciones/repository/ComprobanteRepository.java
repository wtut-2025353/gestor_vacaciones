package com.GHCorp.gestor_vacaciones.repository;

import com.GHCorp.gestor_vacaciones.entity.ComprobanteDoc;
import com.GHCorp.gestor_vacaciones.entity.TipoComprobante;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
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

    @EntityGraph(attributePaths = {"empleado.empresa", "empleado.departamento",
            "vacacionRegistro", "usuarioEmitio"})
    Optional<ComprobanteDoc> findFirstByOrderByFechaEmisionDesc();

    @EntityGraph(attributePaths = {"empleado.empresa", "empleado.departamento",
            "vacacionRegistro", "usuarioEmitio"})
    List<ComprobanteDoc> findByEmpleadoIdOrderByFechaEmisionDesc(Long empleadoId);

    @EntityGraph(attributePaths = {"empleado.empresa", "empleado.departamento",
            "vacacionRegistro", "vacacionRegistro.empleado", "usuarioEmitio"})
    List<ComprobanteDoc> findByVacacionRegistroId(Long vacacionRegistroId);

    List<ComprobanteDoc> findByTipoAndAnuladoFalseOrderByFechaEmisionDesc(TipoComprobante tipo);

    long countByAnuladoFalse();

    @EntityGraph(attributePaths = {"empleado.empresa", "empleado.departamento", "vacacionRegistro", "usuarioEmitio"})
    Optional<ComprobanteDoc> findById(Long id);

    @EntityGraph(attributePaths = {"empleado.empresa", "empleado.departamento", "vacacionRegistro", "usuarioEmitio"})
    @Override
    Page<ComprobanteDoc> findAll(Specification<ComprobanteDoc> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"empleado.empresa", "empleado.departamento", "vacacionRegistro", "usuarioEmitio"})
    @Override
    List<ComprobanteDoc> findAll(Specification<ComprobanteDoc> spec, Sort sort);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from ComprobanteDoc c where c.empleado.id = :empleadoId")
    void deleteByEmpleadoId(@Param("empleadoId") Long empleadoId);
}
