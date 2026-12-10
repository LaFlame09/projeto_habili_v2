import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Avaliacao, AvaliacoesDoProfissional, NOME_CRITERIO } from '../../core/models/avaliacao';
import { ClientePerfil } from '../../core/models/cliente';
import { AvaliacaoApi } from '../../core/services/avaliacao-api';
import { Auth } from '../../core/services/auth';
import { Chat } from '../../core/services/chat';
import { ClienteApi } from '../../core/services/cliente-api';

// Perfil público do cliente: nível, estatísticas e o que os prestadores disseram sobre ele.
@Component({
  selector: 'app-perfil-cliente',
  standalone: false,
  templateUrl: './perfil.html',
  styleUrl: './perfil.scss',
})
export class PerfilCliente implements OnInit {
  private readonly api = inject(ClienteApi);
  private readonly avaliacaoApi = inject(AvaliacaoApi);
  private readonly rota = inject(ActivatedRoute);
  protected readonly auth = inject(Auth);
  protected readonly chat = inject(Chat);

  protected readonly perfil = signal<ClientePerfil | null>(null);
  protected readonly avaliacoes = signal<AvaliacoesDoProfissional | null>(null);
  protected readonly erro = signal<'nao-encontrado' | 'falha' | null>(null);
  protected readonly respondendo = signal<number | null>(null);
  protected readonly erroResposta = signal<string | null>(null);
  protected textoResposta = '';

  protected readonly ehEu = computed(() => this.auth.usuario()?.id === this.perfil()?.usuarioId);

  ngOnInit(): void {
    const id = Number(this.rota.snapshot.paramMap.get('id'));
    this.api.perfil(id).subscribe({
      next: (p) => { this.perfil.set(p); document.title = `${p.nome} · HABILI`; },
      error: (e: { status?: number }) => this.erro.set(e?.status === 404 ? 'nao-encontrado' : 'falha'),
    });
    this.api.avaliacoes(id).subscribe({ next: (a) => this.avaliacoes.set(a), error: () => undefined });
  }

  protected criterios(): { chave: string; nome: string; media: number }[] {
    const medias = this.avaliacoes()?.resumo.mediasPorCriterio ?? {};
    return Object.entries(medias).map(([chave, media]) => ({ chave, nome: NOME_CRITERIO[chave as keyof typeof NOME_CRITERIO], media: media as number }));
  }

  protected conversar(): void { const p = this.perfil(); if (p) this.chat.conversarCom(p.usuarioId); }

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
}
