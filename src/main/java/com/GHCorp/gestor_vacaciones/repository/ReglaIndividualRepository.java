package com.GHCorp.gestor_vacaciones.repository;

import com.GHCorp.gestor_vacaciones.entity.ReglaIndividual;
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
public interface ReglaIndividualRepository
        extends JpaRepository<ReglaIndividual, Long>, JpaSpecificationExecutor<ReglaIndividual> {

    Optional<ReglaIndividual> findByEmpleadoId(Long empleadoId);

    List<ReglaIndividual> findByEmpleadoIdIn(Collection<Long> empleadoIds);

    boolean existsByEmpleadoId(Long empleadoId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from ReglaIndividual r where r.empleado.id = :empleadoId")
    void deleteByEmpleadoId(@Param("empleadoId") Long empleadoId);
}
