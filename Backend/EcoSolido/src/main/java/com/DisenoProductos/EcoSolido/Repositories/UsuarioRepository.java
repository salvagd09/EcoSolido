package com.DisenoProductos.EcoSolido.Repositories;

import com.DisenoProductos.EcoSolido.Models.DTOs.LoginRequestDTO;
import com.DisenoProductos.EcoSolido.Models.Entities.UsuarioEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<UsuarioEntity,Integer> {
    Optional<UsuarioEntity> findByNombreUsuario(String nombreUsuario);
    Optional<UsuarioEntity> findByCorreoElectronico(String correoElectronico);
    Optional<UsuarioEntity> findByTelefono(String telefono);
    boolean existsByTelefono(String telefono);
    boolean existsByCorreoElectronico(String correoElectronico);
    boolean existsByRuc(String ruc);

    /** Suma puntos en una sola sentencia SQL, para no perder puntos si se validan dos reportes a la vez. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE UsuarioEntity u SET u.puntos = u.puntos + :puntos WHERE u.idUsuario = :idUsuario")
    int sumarPuntos(@Param("idUsuario") Integer idUsuario, @Param("puntos") int puntos);
}
