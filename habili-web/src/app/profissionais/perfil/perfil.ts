import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Avaliacao, AvaliacoesDoProfissional, NivelProfissionalDetalhe, NOME_CRITERIO } from '../../core/models/avaliacao';
import { FotosApi, ItemPortfolio } from '../../core/services/fotos-api';
import { urlArquivo } from '../../core/utils/arquivo';
import { AvaliacaoApi } from '../../core/services/avaliacao-api';
import { Chat } from '../../core/services/chat';
import { Auth } from '../../core/services/auth';
import { Profissional } from '../../core/models/profissional';
import { Servico, SUFIXO_COBRANCA } from '../../core/models/servico';
import { Favoritos } from '../../core/services/favoritos';
import { ProfissionalApi } from '../../core/services/profissional-api';
import { ServicoApi } from '../../core/services/servico-api';

// Perfil público do profissional: dados (GET /prestadores/{id}) e serviços dele (GET /servicos).
@Component({
  selector: 'app-perfil-profissional',
  standalone: false,
  styleUrl: './perfil.scss',
  templateUrl: './perfil.html',
})
export class PerfilProfissional implements OnInit {
  private readonly api = inject(ProfissionalApi);
  private readonly chat = inject(Chat);
  private readonly servicoApi = inject(ServicoApi);
  private readonly avaliacaoApi = inject(AvaliacaoApi);
  private readonly fotosApi = inject(FotosApi);
  protected readonly url = urlArquivo;
  protected readonly portfolio = signal<ItemPortfolio[]>([]);
  protected readonly ampliarPortfolio = signal<number | null>(null);
  protected readonly ampliarAvaliacao = signal<{ fotos: string[]; indice: number } | null>(null);
  protected readonly galeriaPortfolio = computed(() => this.portfolio().map((i) => ({ url: i.url, legenda: i.legenda })));
  protected readonly galeriaAvaliacao = computed(() => (this.ampliarAvaliacao()?.fotos ?? []).map((url) => ({ url })));
  protected readonly auth = inject(Auth);
  protected readonly nomesCriterio = NOME_CRITERIO;
  private readonly rota = inject(ActivatedRoute);
  private readonly router = inject(Router);
  protected readonly favoritos = inject(Favoritos);
  protected readonly sufixo = SUFIXO_COBRANCA;

  protected readonly perfil = signal<Profissional | null>(null);
  protected readonly servicos = signal<Servico[]>([]);
  protected readonly carregando = signal(true);
  protected readonly erro = signal<'nao-encontrado' | 'falha' | null>(null);
  protected readonly aba = signal<'sobre' | 'servicos' | 'avaliacoes' | 'portfolio'>('sobre');
  protected readonly avaliacoes = signal<AvaliacoesDoProfissional | null>(null);
  protected readonly nivel = signal<NivelProfissionalDetalhe | null>(null);
  protected readonly respondendo = signal<number | null>(null);
  protected readonly erroResposta = signal<string | null>(null);
  protected textoResposta = '';

  // Só o próprio profissional vê o botão de responder.
  protected readonly ehDono = computed(() => {
    const p = this.perfil();
    return !!p && this.auth.usuario()?.id === p.usuarioId;
  });

  protected criterios(): { chave: string; nome: string; media: number }[] {
    const medias = this.avaliacoes()?.resumo.mediasPorCriterio ?? {};
    return Object.entries(medias).map(([chave, media]) => ({ chave, nome: NOME_CRITERIO[chave as keyof typeof NOME_CRITERIO], media: media as number }));
  }

  protected percentual(r: { atual: number; necessario: number }): number {
    return r.necessario ? Math.min(100, Math.round((r.atual / r.necessario) * 100)) : 100;
  }

  protected mensagem(): void { const p = this.perfil(); if (p) this.chat.conversarCom(p.usuarioId); }

  protected abrirResposta(a: Avaliacao): void { this.respondendo.set(a.id); this.textoResposta = ''; this.erroResposta.set(null); }

  protected enviarResposta(a: Avaliacao): void {
    const texto = this.textoResposta.trim();
    if (texto.length < 3) { this.erroResposta.set('Escreva pelo menos 3 caracteres.'); return; }
    this.avaliacaoApi.responder(a.id, texto).subscribe({
      next: (atualizada) => {
        this.respondendo.set(null);
        this.avaliacoes.update((v) => v && { ...v, avaliacoes: v.avaliacoes.map((x) => (x.id === atualizada.id ? atualizada : x)) });
      },
      error: () => this.erroResposta.set('Não foi possível enviar a resposta.'),
    });
  }

  protected readonly anosNaPlataforma = computed(() => {
    const p = this.perfil();
    if (!p) return 0;
    return Math.floor((Date.now() - new Date(p.desde).getTime()) / (365.25 * 24 * 3600 * 1000));
  });

  protected readonly desdeTexto = computed(() => {
    const p = this.perfil();
    if (!p) return '';
    return new Date(p.desde).toLocaleDateString('pt-BR', { month: 'long', year: 'numeric' });
  });

  ngOnInit(): void {
    this.rota.paramMap.subscribe(() => this.carregar());
  }

  carregar(): void {
    const id = Number(this.rota.snapshot.paramMap.get('id'));
    if (!Number.isInteger(id) || id <= 0) { this.erro.set('nao-encontrado'); this.carregando.set(false); return; }
    this.carregando.set(true);
    this.erro.set(null);
    this.api.buscar(id).subscribe({
      next: (p) => {
        this.perfil.set(p);
        document.title = `${p.nome} · HABILI`;
        this.carregando.set(false);
        this.avaliacaoApi.doProfissional(p.id).subscribe({ next: (v) => this.avaliacoes.set(v), error: () => undefined });
        this.fotosApi.portfolio(p.id).subscribe({ next: (v) => this.portfolio.set(v), error: () => undefined });
        this.avaliacaoApi.nivel(p.id).subscribe({ next: (v) => this.nivel.set(v), error: () => undefined });
        this.servicoApi.listar().subscribe({ next: (todos) => this.servicos.set(todos.filter((s) => s.prestador.id === p.id)), error: () => undefined });
      },
      error: (e: unknown) => {
        this.erro.set(e instanceof HttpErrorResponse && e.status === 404 ? 'nao-encontrado' : 'falha');
        this.carregando.set(false);
      },
    });
  }

  // Um serviço: vai direto ao pedido. Vários: mostra a aba de serviços.
  solicitar(): void {
    const lista = this.servicos();
    if (lista.length === 1) {
      this.router.navigate(['/servicos', lista[0].id], { queryParams: { solicitar: 1 } });
    } else {
      this.aba.set('servicos');
      setTimeout(() => document.getElementById('servicos-do-perfil')?.scrollIntoView({ behavior: 'smooth', block: 'start' }));
    }
  }
}
