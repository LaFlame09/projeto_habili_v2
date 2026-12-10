package com.habili.entidades;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.habili.entidades.enums.CriterioAvaliacao;
import com.habili.entidades.enums.TipoAvaliacao;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.MapKeyEnumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// avaliação feita por uma das partes depois de uma contratação concluída (uma por pessoa por contratação)
@Entity
@Table(name = "avaliacao", uniqueConstraints = @UniqueConstraint(name = "uk_avaliacao_contratacao_avaliador",
        columnNames = { "contratacao_id", "avaliador_id" }))
@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
@Getter
@Setter
@NoArgsConstructor
public class Avaliacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contratacao_id", nullable = false, updatable = false)
    private Contratacao contratacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "avaliador_id", nullable = false, updatable = false)
    private Usuario avaliador;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "avaliado_id", nullable = false, updatable = false)
    private Usuario avaliado;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30, updatable = false)
    private TipoAvaliacao tipo;

    // nota de cada critério (1 a 5)
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "avaliacao_nota", joinColumns = @JoinColumn(name = "avaliacao_id"))
    @MapKeyEnumerated(EnumType.STRING)
    @MapKeyColumn(name = "criterio", length = 30)
    @Column(name = "nota", nullable = false)
    private Map<CriterioAvaliacao, Integer> notas = new HashMap<>();

    // média dos critérios
    @Column(name = "nota_geral", nullable = false, precision = 3, scale = 2)
    private BigDecimal notaGeral;

    @Column(length = 1000)
    private String comentario;

    // resposta pública do avaliado (só em avaliação de cliente sobre prestador)
    @Column(length = 500)
    private String resposta;

    @Column(name = "resposta_em")
    private LocalDateTime respostaEm;

    // fotos do serviço anexadas pelo autor (nomes dos arquivos, no máximo 3)
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "avaliacao_foto", joinColumns = @JoinColumn(name = "avaliacao_id"))
    @OrderColumn(name = "ordem")
    @Column(name = "arquivo", length = 40)
    private List<String> fotos = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;
}
