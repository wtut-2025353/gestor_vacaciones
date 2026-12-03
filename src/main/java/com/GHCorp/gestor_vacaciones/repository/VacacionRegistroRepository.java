package com.GHCorp.gestor_vacaciones.repository;

import com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado;
import com.GHCorp.gestor_vacaciones.entity.EstadoVacacion;
import com.GHCorp.gestor_vacaciones.entity.VacacionRegistro;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface VacacionRegistroRepository
        extends JpaRepository<VacacionRegistro, Long>, JpaSpecificationExecutor<VacacionRegistro> {

    /** Carga empleado (empresa/departamento) y usuario en la misma consulta. */
    @EntityGraph(attributePaths = {"empleado.empresa", "empleado.departamento", "usuarioRegistro"})
    List<VacacionRegistro> findByEmpleadoIdOrderByFechaInicioDesc(Long empleadoId);

    @EntityGraph(attributePaths = {"empleado.empresa", "empleado.departamento", "usuarioRegistro"})
    @Override
    Optional<VacacionRegistro> findById(Long id);

    List<VacacionRegistro> findByEmpleadoIdAndEstadoOrderByFechaInicioDesc(Long empleadoId, EstadoVacacion estado);

    List<VacacionRegistro> findByEstadoOrderByFechaInicioAsc(EstadoVacacion estado);

    List<VacacionRegistro> findByFechaInicioBetweenOrderByFechaInicioAsc(LocalDate desde, LocalDate hasta);

    List<VacacionRegistro> findByEmpleadoIdAndFechaInicioAndFechaFin(Long empleadoId, LocalDate fechaInicio,
                                                                     LocalDate fechaFin);

    long countByEstado(EstadoVacacion estado);

    boolean existsByEmpleadoIdAndEstado(Long empleadoId, EstadoVacacion estado);

    @EntityGraph(attributePaths = {"empleado.empresa", "empleado.departamento", "usuarioRegistro"})
    List<VacacionRegistro> findByEmpleadoIdInAndEstadoNotOrderByEmpleadoIdAscFechaInicioAsc(
            Collection<Long> empleadoIds, EstadoVacacion estado);

    @EntityGraph(attributePaths = {"empleado.empresa", "empleado.departamento", "usuarioRegistro"})
    List<VacacionRegistro> findByEmpleadoIdAndEstadoNotOrderByFechaInicioDesc(Long empleadoId, EstadoVacacion estado);

    @EntityGraph(attributePaths = {"empleado.empresa", "empleado.departamento", "usuarioRegistro"})
    List<VacacionRegistro> findTop5ByEstadoNotOrderByFechaRegistroDesc(EstadoVacacion estado);

    /** Solicitudes recientes excluyendo las importaciones masivas de Excel. */
    @EntityGraph(attributePaths = {"empleado.empresa", "empleado.departamento", "usuarioRegistro"})
    @Query("select v from VacacionRegistro v "
            + "where v.estado <> :anulada and (v.origen is null or v.origen <> :origenImportado) "
            + "order by v.fechaRegistro desc")
    List<VacacionRegistro> findRecientesExcluyendoOrigen(@Param("anulada") EstadoVacacion anulada,
                                                         @Param("origenImportado") String origenImportado,
                                                         Pageable pageable);

    @EntityGraph(attributePaths = {"empleado.empresa", "empleado.departamento", "usuarioRegistro"})
    List<VacacionRegistro> findByEstadoNotAndFechaFinGreaterThanEqualOrderByFechaFinAsc(
            EstadoVacacion estado, LocalDate fecha);

    @EntityGraph(attributePaths = {"empleado.empresa", "empleado.departamento", "usuarioRegistro"})
    List<VacacionRegistro> findByEstadoNotAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqualOrderByFechaInicioDesc(
            EstadoVacacion estado, LocalDate fechaFin, LocalDate fechaInicio);

    @Query("select count(distinct v.empleado.id) from VacacionRegistro v "
            + "where v.estado <> :anulada and v.fechaInicio <= :hoy and v.fechaFin >= :hoy")
    long contarEmpleadosDeVacaciones(@Param("hoy") LocalDate hoy, @Param("anulada") EstadoVacacion anulada);

    @Query("select count(distinct v.empleado.id) from VacacionRegistro v "
            + "where v.estado <> :anulada and v.fechaInicio <= :hasta and v.fechaFin >= :desde")
    long contarEmpleadosConVacacionesEntre(@Param("desde") LocalDate desde,
                                            @Param("hasta") LocalDate hasta,
                                            @Param("anulada") EstadoVacacion anulada);

    @Query("select count(distinct v.empleado.id) from VacacionRegistro v "
            + "where v.estado <> :anulada and v.fechaFin between :desde and :hasta")
    long contarEmpleadosQueRegresanEntre(@Param("desde") LocalDate desde,
                                          @Param("hasta") LocalDate hasta,
                                          @Param("anulada") EstadoVacacion anulada);

    @Query("select count(distinct v.empleado.id) from VacacionRegistro v "
            + "where v.empleado.departamento.id = :departamentoId "
            + "and v.empleado.id <> :empleadoId "
            + "and v.empleado.estado = :estadoEmpleado "
            + "and v.estado <> :anulada "
            + "and v.fechaInicio <= :fin and v.fechaFin >= :inicio")
    long contarCoincidenciasDepartamento(@Param("departamentoId") Long departamentoId,
                                          @Param("empleadoId") Long empleadoId,
                                          @Param("inicio") LocalDate inicio,
                                          @Param("fin") LocalDate fin,
                                          @Param("estadoEmpleado") EstadoEmpleado estadoEmpleado,
                                          @Param("anulada") EstadoVacacion anulada);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from VacacionRegistro v where v.empleado.id = :empleadoId")
    void deleteByEmpleadoId(@Param("empleadoId") Long empleadoId);
}
