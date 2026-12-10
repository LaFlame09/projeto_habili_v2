package com.habili.repositorios;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.habili.entidades.PortfolioItem;

public interface PortfolioItemRepositorio extends JpaRepository<PortfolioItem, Long> {

    List<PortfolioItem> findByPrestadorIdOrderByCriadoEmDescIdDesc(Long prestadorId);

    long countByPrestadorId(Long prestadorId);

    boolean existsByPrestadorIdAndArquivo(Long prestadorId, String arquivo);

    List<PortfolioItem> findByPrestadorIdAndOrigemAvaliacaoTrue(Long prestadorId);
}
