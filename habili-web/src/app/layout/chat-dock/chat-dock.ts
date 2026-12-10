import { Component, computed, ElementRef, effect, inject, signal, untracked, viewChild } from '@angular/core';
import { Conversa, PessoaChat, ServicoMarcado } from '../../core/models/chat';
import { SUFIXO_COBRANCA } from '../../core/models/servico';
import { Auth } from '../../core/services/auth';
import { Chat } from '../../core/services/chat';
import { ChatApi } from '../../core/services/chat-api';
import { ServicoApi } from '../../core/services/servico-api';

// Ícone de chat sempre na tela (com bolinha de novas mensagens) e o painel de conversas.
@Component({
  selector: 'app-chat-dock',
  standalone: false,
  templateUrl: './chat-dock.html',
  styleUrl: './chat-dock.scss',
})
export class ChatDock {
  protected readonly chat = inject(Chat);
  protected readonly auth = inject(Auth);
  private readonly api = inject(ChatApi);
  private readonly servicoApi = inject(ServicoApi);
  protected readonly sufixo = SUFIXO_COBRANCA;

  protected texto = '';
  protected readonly modo = signal<'lista' | 'nova'>('lista');
  protected busca = '';
  protected readonly pessoas = signal<PessoaChat[]>([]);
  protected readonly buscando = signal(false);
  protected readonly escolhendo = signal(false);
  protected readonly servicosDisponiveis = signal<ServicoMarcado[]>([]);

  private readonly fim = viewChild<ElementRef<HTMLElement>>('fim');
  private temporizador: ReturnType<typeof setTimeout> | undefined;

  protected readonly total = computed(() => this.chat.naoLidas());

  constructor() {
    // sempre que chegam mensagens, rola até a última
    effect(() => {
      this.chat.mensagens();
      untracked(() => setTimeout(() => this.fim()?.nativeElement.scrollIntoView?.({ block: 'end' })));
    });
  }

  protected souEu(autorId: number): boolean { return autorId === this.auth.usuario()?.id; }

  protected abrirLista(): void { this.modo.set('lista'); this.chat.voltarParaLista(); }

  protected buscar(): void {
    clearTimeout(this.temporizador);
    const q = this.busca.trim();
    if (q.length < 2) { this.pessoas.set([]); return; }
    this.temporizador = setTimeout(() => {
      this.buscando.set(true);
      this.api.pessoas(q).subscribe({
        next: (p) => { this.pessoas.set(p); this.buscando.set(false); },
        error: () => this.buscando.set(false),
      });
    }, 300);
  }

  protected escolherPessoa(p: PessoaChat): void {
    this.modo.set('lista');
    this.busca = '';
    this.pessoas.set([]);
    this.chat.conversarComPessoa(p);
  }

  protected enviar(): void {
    this.chat.enviar(this.texto);
    this.texto = '';
  }

  protected aoTeclar(e: KeyboardEvent): void {
    if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); this.enviar(); }
  }

  // serviços dos dois participantes da conversa, para marcar na mensagem
  protected abrirMarcador(c: Conversa): void {
    this.escolhendo.set(true);
    const meuId = this.auth.usuario()?.id;
    this.servicoApi.listar().subscribe({
      next: (lista) => this.servicosDisponiveis.set(
        lista
          .filter((s) => s.prestador.usuarioId === c.outro.id || s.prestador.usuarioId === meuId)
          .map((s) => ({ id: s.id, titulo: s.titulo, preco: s.preco, tipoCobranca: s.tipoCobranca, prestador: s.prestador.nome })),
      ),
      error: () => this.servicosDisponiveis.set([]),
    });
  }

  protected marcar(s: ServicoMarcado): void { this.chat.servicoMarcado.set(s); this.escolhendo.set(false); }

  protected previa(c: Conversa): string {
    const u = c.ultima;
    if (!u) return 'Diga olá 👋';
    const t = u.servico && !u.texto ? 'Serviço: ' + u.servico.titulo : u.texto;
    return (u.autorId === this.auth.usuario()?.id ? 'Você: ' : '') + t;
  }
}
