import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, input, signal } from '@angular/core';
import { mensagemDoErro } from '../../core/interceptors/erro-interceptor';
import {
  DisputaDetalhe, EtapaAndamento, LinhaDoTempo, MotivoDisputa, NOME_ETAPA, NOME_MOTIVO, PassoHistorico, SituacaoDisputa,
} from '../../core/models/acompanhamento';
import { NOME_STATUS, Papel, StatusContratacao } from '../../core/models/contratacao';
import { AcompanhamentoApi } from '../../core/services/acompanhamento-api';

// "Acompanhar" um pedido: histórico de propostas, andamento do serviço (TRACK) e problemas (RESOLVE).
// Os dados só são buscados quando a pessoa abre o painel.
@Component({
  selector: 'app-acompanhar-pedido',
  standalone: false,
  styleUrl: './acompanhar-pedido.scss',
  templateUrl: './acompanhar-pedido.html',
})
export class AcompanharPedido {
  private readonly api = inject(AcompanhamentoApi);

  readonly pedidoId = input.required<number>();
  readonly status = input.required<StatusContratacao>();
  readonly papel = input.required<Papel>();

  protected readonly nomeStatus = NOME_STATUS;
  protected readonly nomeEtapa = NOME_ETAPA;
  protected readonly nomeMotivo = NOME_MOTIVO;
  protected readonly motivos = Object.keys(NOME_MOTIVO) as MotivoDisputa[];

  protected readonly aberto = signal(false);
  protected readonly historico = signal<PassoHistorico[] | null>(null);
  protected readonly andamento = signal<LinhaDoTempo | null>(null);
  protected readonly disputa = signal<SituacaoDisputa | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected readonly ocupado = signal(false);

  protected notaEtapa = '';
  protected motivo: MotivoDisputa = 'OUTRO';
  protected descricao = '';
  protected textoMensagem = '';
  protected abrindoDisputa = signal(false);

  protected alternar(): void {
    this.aberto.update((v) => !v);
    if (this.aberto() && !this.historico()) this.carregar();
  }

  private carregar(): void {
    this.api.historico(this.pedidoId()).subscribe({ next: (v) => this.historico.set(v), error: () => this.historico.set([]) });
    this.api.andamento(this.pedidoId()).subscribe({ next: (v) => this.andamento.set(v), error: () => undefined });
    this.api.disputa(this.pedidoId()).subscribe({ next: (v) => this.disputa.set(v), error: () => undefined });
  }

  protected registrar(etapa: EtapaAndamento): void {
    this.executar(this.api.registrar(this.pedidoId(), etapa, this.notaEtapa.trim()), () => {
      this.notaEtapa = '';
      this.api.andamento(this.pedidoId()).subscribe((v) => this.andamento.set(v));
    });
  }

  protected abrirDisputa(): void {
    if (this.descricao.trim().length < 10) { this.erro.set('Descreva o problema com pelo menos 10 caracteres.'); return; }
    this.executar(this.api.abrirDisputa(this.pedidoId(), this.motivo, this.descricao.trim()), (d: DisputaDetalhe) => {
      this.descricao = '';
      this.abrindoDisputa.set(false);
      this.disputa.set({ podeAbrir: false, motivoBloqueio: null, atual: d });
    });
  }

  protected enviarMensagem(): void {
    if (!this.textoMensagem.trim()) return;
    this.executar(this.api.mensagem(this.pedidoId(), this.textoMensagem.trim()), (d: DisputaDetalhe) => {
      this.textoMensagem = '';
      this.disputa.update((s) => s && { ...s, atual: d });
    });
  }

  private executar<T>(chamada: import('rxjs').Observable<T>, depois: (v: T) => void): void {
    this.erro.set(null);
    this.ocupado.set(true);
    chamada.subscribe({
      next: (v) => { this.ocupado.set(false); depois(v); },
      error: (e: unknown) => {
        this.ocupado.set(false);
        this.erro.set(e instanceof HttpErrorResponse ? mensagemDoErro(e) : 'Não foi possível concluir a ação.');
      },
    });
  }
}
