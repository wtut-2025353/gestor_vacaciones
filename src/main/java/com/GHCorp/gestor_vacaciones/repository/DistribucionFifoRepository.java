package com.GHCorp.gestor_vacaciones.repository;

import com.GHCorp.gestor_vacaciones.entity.DistribucionFifo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DistribucionFifoRepository
        extends JpaRepository<DistribucionFifo, Long>, JpaSpecificationExecutor<DistribucionFifo> {

    @EntityGraph(attributePaths = {"periodoAcreditado", "vacacionRegistro"})
    List<DistribucionFifo> findByVacacionRegistroId(Long vacacionRegistroId);

    List<DistribucionFifo> findByPeriodoAcreditadoId(Long periodoAcreditadoId);

    void deleteByVacacionRegistroId(Long vacacionRegistroId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from DistribucionFifo d where d.vacacionRegistro.empleado.id = :empleadoId")
    void deleteByEmpleadoId(@Param("empleadoId") Long empleadoId);
}
