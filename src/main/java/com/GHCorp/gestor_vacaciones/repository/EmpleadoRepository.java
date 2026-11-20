package com.GHCorp.gestor_vacaciones.repository;

import com.GHCorp.gestor_vacaciones.entity.Empleado;
import com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmpleadoRepository extends JpaRepository<Empleado, Long>, JpaSpecificationExecutor<Empleado> {

    /** Carga empresa y departamento en la misma consulta (evita N+1 en listados). */
    @EntityGraph(attributePaths = {"empresa", "departamento"})
    Optional<Empleado> findByNombreCompletoIgnoreCase(String nombreCompleto);

    boolean existsByNombreCompletoIgnoreCase(String nombreCompleto);

    @EntityGraph(attributePaths = {"empresa", "departamento"})
    List<Empleado> findAllByOrderByNombreCompletoAsc();

    @Query("select count(distinct e.empresa.id) from Empleado e where e.estado = :estado")
    long countEmpresasDistintasPorEstado(@Param("estado") EstadoEmpleado estado);

    @EntityGraph(attributePaths = {"empresa", "departamento"})
    Optional<Empleado> findById(Long id);

    @EntityGraph(attributePaths = {"empresa", "departamento"})
    Optional<Empleado> findByCorreoIgnoreCase(String correo);

    @EntityGraph(attributePaths = {"empresa", "departamento"})
    List<Empleado> findByEstado(EstadoEmpleado estado);

    @EntityGraph(attributePaths = {"empresa", "departamento"})
    List<Empleado> findByEstadoOrderByNombreCompletoAsc(EstadoEmpleado estado);

    @EntityGraph(attributePaths = {"empresa", "departamento"})
    List<Empleado> findByEmpresaIdOrderByNombreCompletoAsc(Long empresaId);

    @EntityGraph(attributePaths = {"empresa", "departamento"})
    List<Empleado> findByDepartamentoIdOrderByNombreCompletoAsc(Long departamentoId);

    @EntityGraph(attributePaths = {"empresa", "departamento"})
    List<Empleado> findByNombreCompletoContainingIgnoreCaseOrderByNombreCompletoAsc(String nombre);

    long countByEstado(EstadoEmpleado estado);
}
