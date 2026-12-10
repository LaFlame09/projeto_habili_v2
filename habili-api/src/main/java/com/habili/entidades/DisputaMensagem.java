package com.habili.entidades;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;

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
import lombok.Getter;
import lombok.NoArgsConstructor;

// mensagem trocada entre as partes dentro de uma disputa
@Entity
@Immutable
@Table(name = "disputa_mensagem")
@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
@Getter
@NoArgsConstructor
public class DisputaMensagem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "disputa_id", nullable = false, updatable = false)
    private Disputa disputa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "autor_id", nullable = false, updatable = false)
    private Usuario autor;

    @Column(nullable = false, length = 1000, updatable = false)
    private String texto;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    public DisputaMensagem(Disputa disputa, Usuario autor, String texto) {
        this.disputa = disputa;
        this.autor = autor;
        this.texto = texto;
    }
}
