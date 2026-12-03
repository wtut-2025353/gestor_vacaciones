package com.GHCorp.gestor_vacaciones.repository;

import com.GHCorp.gestor_vacaciones.entity.PeriodoAcreditado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface PeriodoAcreditadoRepository
        extends JpaRepository<PeriodoAcreditado, Long>, JpaSpecificationExecutor<PeriodoAcreditado> {

    List<PeriodoAcreditado> findByEmpleadoIdOrderByNumeroAniversarioAsc(Long empleadoId);

    List<PeriodoAcreditado> findByEmpleadoIdOrderByFechaInicioAsc(Long empleadoId);

    Optional<PeriodoAcreditado> findByEmpleadoIdAndNumeroAniversario(Long empleadoId, int numeroAniversario);

    boolean existsByEmpleadoIdAndNumeroAniversario(Long empleadoId, int numeroAniversario);

    long countByEmpleadoId(Long empleadoId);

    List<PeriodoAcreditado> findByEmpleadoIdInOrderByEmpleadoIdAscNumeroAniversarioAsc(Collection<Long> empleadoIds);

    List<PeriodoAcreditado> findByPendientesDiasIsNull();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from PeriodoAcreditado p where p.empleado.id = :empleadoId")
    void deleteByEmpleadoId(@Param("empleadoId") Long empleadoId);
}
