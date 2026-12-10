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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// foto de trabalho feito, mostrada no perfil público do prestador (PORTFOLIO)
@Entity
@Table(name = "portfolio_item")
@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
@Getter
@Setter
@NoArgsConstructor
public class PortfolioItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prestador_id", nullable = false, updatable = false)
    private PrestadorPerfil prestador;

    @Column(nullable = false, length = 40, updatable = false)
    private String arquivo;

    @Column(length = 200)
    private String legenda;

    // true quando a foto veio de uma avaliação de cliente (o arquivo pertence à avaliação, não é apagado com o item)
    @Column(name = "origem_avaliacao", nullable = false, columnDefinition = "boolean default false")
    private boolean origemAvaliacao;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;
}
