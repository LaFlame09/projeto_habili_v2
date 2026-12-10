package com.habili.entidades;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// conversa entre duas pessoas (cliente/prestador em qualquer combinação); uma por par, guardada com o menor id primeiro
@Entity
@Table(name = "conversa", uniqueConstraints = @UniqueConstraint(columnNames = { "usuario_menor_id", "usuario_maior_id" }))
@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
@Getter
@Setter
@NoArgsConstructor
public class Conversa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_menor_id", nullable = false, updatable = false)
    private Usuario usuarioMenor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_maior_id", nullable = false, updatable = false)
    private Usuario usuarioMaior;

    // id da última mensagem que cada pessoa já viu (as mensagens com id maior, de outra pessoa, são "não lidas")
    @Column(name = "lido_ate_menor")
    private Long lidoAteMenor;

    @Column(name = "lido_ate_maior")
    private Long lidoAteMaior;

    @Column(name = "ultima_mensagem_em", nullable = false)
    private LocalDateTime ultimaMensagemEm;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    public boolean participa(Long usuarioId) {
        return usuarioMenor.getId().equals(usuarioId) || usuarioMaior.getId().equals(usuarioId);
    }

    public Usuario outro(Long usuarioId) {
        return usuarioMenor.getId().equals(usuarioId) ? usuarioMaior : usuarioMenor;
    }

    public long lidoAte(Long usuarioId) {
        Long v = usuarioMenor.getId().equals(usuarioId) ? lidoAteMenor : lidoAteMaior;
        return v == null ? 0 : v;
    }

    public void marcarLidoAte(Long usuarioId, long mensagemId) {
        if (usuarioMenor.getId().equals(usuarioId)) {
            lidoAteMenor = mensagemId;
        } else {
            lidoAteMaior = mensagemId;
        }
    }
}
