import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { mensagemDoErro } from '../core/interceptors/erro-interceptor';
import { Disputa, DisputaDetalhe, NOME_MOTIVO } from '../core/models/acompanhamento';
import { AcompanhamentoApi } from '../core/services/acompanhamento-api';

// Área do ADMIN: disputas abertas, conversa das partes e resolução (GET /disputas, PUT /disputas/{id}/resolucao).
@Component({
  selector: 'app-gestao-disputas',
  standalone: false,
  templateUrl: './gestao-disputas.html',
  styleUrl: './gestao-disputas.scss',
})
export class GestaoDisputas implements OnInit {
  private readonly api = inject(AcompanhamentoApi);

  protected readonly nomeMotivo = NOME_MOTIVO;
  protected readonly lista = signal<Disputa[] | null>(null);
  protected readonly selecionada = signal<DisputaDetalhe | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected resolucao = '';

  ngOnInit(): void { this.carregar(); }

  protected carregar(): void {
    this.api.disputasAbertas().subscribe({
      next: (v) => this.lista.set(v),
      error: () => { this.lista.set([]); this.erro.set('Não foi possível carregar as disputas.'); },
    });
  }

  protected abrir(d: Disputa): void {
    this.erro.set(null);
    this.resolucao = '';
    this.api.detalheDisputa(d.id).subscribe({ next: (v) => this.selecionada.set(v), error: () => this.erro.set('Não foi possível abrir a disputa.') });
  }

  protected resolver(): void {
    const sel = this.selecionada();
    if (!sel) return;
    this.api.resolver(sel.disputa.id, this.resolucao.trim()).subscribe({
      next: () => { this.selecionada.set(null); this.carregar(); },
      error: (e: unknown) => this.erro.set(e instanceof HttpErrorResponse ? mensagemDoErro(e) : 'Não foi possível resolver.'),
    });
  }
}
