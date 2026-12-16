package com.DisenoProductos.EcoSolido.Repositories;

import com.DisenoProductos.EcoSolido.Models.Entities.ReceptorEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReceptorRepository extends JpaRepository<ReceptorEntity, Integer> {
    List<ReceptorEntity> findByActivoTrueOrderByRazonSocialAsc();
    java.util.Optional<ReceptorEntity> findByRuc(String ruc);
}
