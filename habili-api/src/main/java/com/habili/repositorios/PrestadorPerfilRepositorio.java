package com.habili.repositorios;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.habili.entidades.PrestadorPerfil;

import jakarta.persistence.LockModeType;

public interface PrestadorPerfilRepositorio extends JpaRepository<PrestadorPerfil, Long> {

    Optional<PrestadorPerfil> findByUsuarioId(Long usuarioId);

    Optional<PrestadorPerfil> findByUsuarioIdAndAtivoTrue(Long usuarioId);

    boolean existsByUsuarioIdAndAtivoTrue(Long usuarioId);

    long countByAtivoTrue();

    // perfil público: só prestadores ativos
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "usuario" })
    Optional<PrestadorPerfil> findByIdAndAtivoTrue(Long id);

    // busca o prestador com trava
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PrestadorPerfil p where p.id = :id")
    Optional<PrestadorPerfil> travar(Long id);
}
