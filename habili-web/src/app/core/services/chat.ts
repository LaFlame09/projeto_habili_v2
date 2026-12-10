import { computed, effect, inject, Service, signal, untracked } from '@angular/core';
import { Router } from '@angular/router';
import { Conversa, Mensagem, PessoaChat, ServicoMarcado } from '../models/chat';
import { Auth } from './auth';
import { ChatApi } from './chat-api';
import { Notificacoes } from './notificacoes';

// Estado do chat (painel flutuante). Sem WebSocket: consulta periodicamente — a lista a cada 15 s,
// a conversa aberta a cada 4 s (só mensagens mais novas que a última recebida).
@Service()
export class Chat {
  private readonly api = inject(ChatApi);
  private readonly auth = inject(Auth);
  private readonly router = inject(Router);
  private readonly notificacoes = inject(Notificacoes);

  readonly aberto = signal(false);
  readonly conversas = signal<Conversa[]>([]);
  readonly ativa = signal<Conversa | null>(null);
  readonly mensagens = signal<Mensagem[]>([]);
  readonly servicoMarcado = signal<ServicoMarcado | null>(null);
  readonly enviando = signal(false);
  readonly erro = signal<string | null>(null);

  readonly naoLidas = computed(() => this.notificacoes.mensagensNaoLidas());

  constructor() {
    effect((onCleanup) => {
      if (!this.aberto() || !this.auth.usuario()) return;
      const id = this.ativa()?.id;
      const buscar = () => (id ? this.atualizarMensagens(id) : this.carregarConversas());
      untracked(buscar);
      const t = setInterval(buscar, id ? 4000 : 15000);
      onCleanup(() => clearInterval(t));
    });
    // saiu da conta: fecha e limpa tudo
    effect(() => {
      if (!this.auth.usuario()) untracked(() => this.reiniciar());
    });
  }

  alternar(): void { this.aberto() ? this.fechar() : this.abrir(); }
  abrir(): void { this.aberto.set(true); }
  fechar(): void { this.aberto.set(false); }

  carregarConversas(): void {
    this.api.conversas().subscribe({ next: (l) => this.conversas.set(l), error: () => undefined });
  }

  voltarParaLista(): void {
    this.ativa.set(null);
    this.mensagens.set([]);
    this.servicoMarcado.set(null);
    this.erro.set(null);
    this.carregarConversas();
    this.notificacoes.carregar().subscribe({ error: () => undefined });
  }

  abrirConversa(c: Conversa): void {
    this.ativa.set(c);
    this.mensagens.set([]);
    this.erro.set(null);
    this.aberto.set(true);
    this.api.mensagens(c.id).subscribe({ next: (m) => { this.mensagens.set(m); this.marcarLida(c.id); }, error: () => undefined });
  }

  // Começa (ou retoma) a conversa com alguém; opcionalmente já deixa um serviço marcado.
  // Quem não está logado vai para o login e volta para a mesma página.
  conversarCom(usuarioId: number, servico?: ServicoMarcado | null): void {
    if (!this.auth.usuario()) {
      this.router.navigate(['/login'], { queryParams: { voltar: this.router.url } });
      return;
    }
    this.api.abrir(usuarioId).subscribe({
      next: (c) => {
        this.abrirConversa(c);
        this.servicoMarcado.set(servico ?? null);
      },
    });
  }

  conversarComPessoa(p: PessoaChat): void { this.conversarCom(p.id); }

  enviar(texto: string): void {
    const conversa = this.ativa();
    const limpo = texto.trim();
    if (!conversa || !limpo || this.enviando()) return;
    this.enviando.set(true);
    this.erro.set(null);
    this.api.enviar(conversa.id, limpo, this.servicoMarcado()?.id).subscribe({
      next: (m) => {
        this.mensagens.update((l) => (l.some((x) => x.id === m.id) ? l : [...l, m]));
        this.servicoMarcado.set(null);
        this.enviando.set(false);
      },
      error: () => { this.erro.set('Não foi possível enviar. Tente de novo.'); this.enviando.set(false); },
    });
  }

  private atualizarMensagens(id: number): void {
    const ultimo = this.mensagens().at(-1)?.id;
    this.api.mensagens(id, ultimo).subscribe({
      next: (novas) => {
        if (this.ativa()?.id !== id) return;
        if (!novas.length) return;
        this.mensagens.update((l) => [...l, ...novas.filter((n) => !l.some((x) => x.id === n.id))]);
        this.marcarLida(id);
      },
      error: () => undefined,
    });
  }

  private marcarLida(id: number): void {
    this.api.lida(id).subscribe({
      next: () => {
        this.conversas.update((l) => l.map((c) => (c.id === id ? { ...c, naoLidas: 0 } : c)));
        this.notificacoes.carregar().subscribe({ error: () => undefined });
      },
      error: () => undefined,
    });
  }

  private reiniciar(): void {
    this.aberto.set(false);
    this.conversas.set([]);
    this.ativa.set(null);
    this.mensagens.set([]);
    this.servicoMarcado.set(null);
  }
}
