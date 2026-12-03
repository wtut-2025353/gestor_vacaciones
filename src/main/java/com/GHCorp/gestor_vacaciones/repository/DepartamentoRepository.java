package com.GHCorp.gestor_vacaciones.repository;

import com.GHCorp.gestor_vacaciones.entity.Departamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DepartamentoRepository extends JpaRepository<Departamento, Long>, JpaSpecificationExecutor<Departamento> {

    List<Departamento> findByEmpresaIdOrderByNombreAsc(Long empresaId);

    List<Departamento> findByEmpresaIdAndNombreContainingIgnoreCaseOrderByNombreAsc(Long empresaId, String nombre);

    Optional<Departamento> findByNombreIgnoreCaseAndEmpresaId(String nombre, Long empresaId);

    boolean existsByNombreIgnoreCaseAndEmpresaId(String nombre, Long empresaId);

    @Query("select distinct d.nombre from Departamento d order by d.nombre")
    List<String> findNombresDistintos();
}
