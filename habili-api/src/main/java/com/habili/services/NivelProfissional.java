package com.habili.services;

import java.util.ArrayList;
import java.util.List;

/**
 * Nível HABILI do prestador. Cálculo puro (sem banco): o nível depende do conjunto de indicadores, não só da
 * nota — quem tem poucas avaliações perfeitas não passa quem tem muitos serviços bem executados.
 */
public final class NivelProfissional {

    private NivelProfissional() {
    }

    public record Indicadores(long concluidas, long canceladasPeloPrestador, long avaliacoes, double notaMedia) {

        // concluídas / (concluídas + canceladas pelo próprio prestador); 100% se ainda não há histórico
        public double taxaConclusao() {
            long total = concluidas + canceladasPeloPrestador;
            return total == 0 ? 1.0 : (double) concluidas / total;
        }
    }

    public record Nivel(int numero, String nome) {
    }

    public record Requisito(String descricao, double atual, double necessario, boolean cumprido) {
    }

    // nível atual, próximo (nulo no topo) e o que falta para chegar nele
    // degrau da escada completa (para a tela "Meu Progresso" desenhar todos os níveis)
    public record Degrau(int numero, String nome, long concluidas, long avaliacoes, double nota, long taxaPct) {
    }

    // números atuais do prestador
    public record Resumo(long concluidas, long canceladasPeloPrestador, long avaliacoes, double notaMedia,
            long taxaConclusaoPct) {
    }

    public record Detalhe(Nivel atual, Nivel proximo, List<Requisito> requisitos, List<Degrau> escada,
            Resumo indicadores) {
    }

    private record Regra(int numero, String nome, long concluidas, long avaliacoes, double nota, double taxa) {

        Nivel nivel() {
            return new Nivel(numero, nome);
        }

        boolean atendidaPor(Indicadores i) {
            return i.concluidas() >= concluidas && i.avaliacoes() >= avaliacoes && i.notaMedia() >= nota
                    && i.taxaConclusao() >= taxa;
        }
    }

    private static final List<Regra> REGRAS = List.of(
            new Regra(1, "Iniciante", 0, 0, 0, 0),
            new Regra(2, "Bronze", 3, 0, 0, 0),
            new Regra(3, "Prata", 10, 5, 4.0, 0.70),
            new Regra(4, "Ouro", 30, 15, 4.5, 0.80),
            new Regra(5, "Elite", 100, 50, 4.7, 0.90));

    // maior nível cujos critérios são todos atendidos
    public static Nivel calcular(Indicadores indicadores) {
        Regra atual = REGRAS.get(0);
        for (Regra regra : REGRAS) {
            if (regra.atendidaPor(indicadores)) {
                atual = regra;
            }
        }
        return atual.nivel();
    }

    public static Detalhe detalhar(Indicadores indicadores) {
        Nivel atual = calcular(indicadores);
        List<Degrau> escada = REGRAS.stream().map(r -> new Degrau(r.numero(), r.nome(), r.concluidas(),
                r.avaliacoes(), r.nota(), Math.round(r.taxa() * 100.0))).toList();
        Resumo resumo = new Resumo(indicadores.concluidas(), indicadores.canceladasPeloPrestador(),
                indicadores.avaliacoes(), arredondar(indicadores.notaMedia()),
                Math.round(indicadores.taxaConclusao() * 100.0));
        if (atual.numero() >= REGRAS.size()) {
            return new Detalhe(atual, null, List.of(), escada, resumo);
        }
        Regra proxima = REGRAS.get(atual.numero()); // índice = número do nível atual
        List<Requisito> requisitos = new ArrayList<>();
        requisitos.add(new Requisito("Serviços concluídos", indicadores.concluidas(), proxima.concluidas(),
                indicadores.concluidas() >= proxima.concluidas()));
        if (proxima.avaliacoes() > 0) {
            requisitos.add(new Requisito("Avaliações recebidas", indicadores.avaliacoes(), proxima.avaliacoes(),
                    indicadores.avaliacoes() >= proxima.avaliacoes()));
        }
        if (proxima.nota() > 0) {
            requisitos.add(new Requisito("Nota média", arredondar(indicadores.notaMedia()), proxima.nota(),
                    indicadores.notaMedia() >= proxima.nota()));
        }
        if (proxima.taxa() > 0) {
            double atualPct = Math.round(indicadores.taxaConclusao() * 100.0);
            requisitos.add(new Requisito("Taxa de conclusão (%)", atualPct, Math.round(proxima.taxa() * 100.0),
                    indicadores.taxaConclusao() >= proxima.taxa()));
        }
        return new Detalhe(atual, proxima.nivel(), requisitos, escada, resumo);
    }

    private static double arredondar(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
