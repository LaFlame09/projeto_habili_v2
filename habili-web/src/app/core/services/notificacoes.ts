import { HttpClient, HttpContext } from '@angular/common/http';
import { computed, inject, Service, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { SEM_AVISO_DE_ERRO } from '../interceptors/erro-interceptor';

export interface Aviso {
  id: string;
  tipo: 'pedido' | 'mensagem';
  titulo: string;
  texto: string;
  link: string | null; // rota a abrir ao clicar; nulo = abre o chat
  criadoEm: string;
  lida: boolean;
}

const MAX_AVISOS = 30;
const DURACAO_TOAST_MS = 8000;

export interface ResumoNotificacoes { pedidosNovos: number; pedidosNovosIds: number[]; pedidosPendentes: number; mensagensNaoLidas?: number; }

// Avisos do prestador: novos pedidos de serviço (GET /notificacoes/resumo) e "visto" (POST /notificacoes/pedidos-vistos).
@Service()
export class Notificacoes {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/notificacoes`;
  private readonly silencioso = { context: new HttpContext().set(SEM_AVISO_DE_ERRO, true) };

  readonly resumo = signal<ResumoNotificacoes | null>(null);
  readonly pedidosNovos = computed(() => this.resumo()?.pedidosNovos ?? 0);
  readonly mensagensNaoLidas = computed(() => this.resumo()?.mensagensNaoLidas ?? 0);

  // ---- Central de notificações: histórico (guardado neste navegador, por usuário) e avisos laterais ----
  readonly avisos = signal<Aviso[]>([]);
  readonly toasts = signal<Aviso[]>([]);
  readonly naoLidos = computed(() => this.avisos().filter((a) => !a.lida).length);
  private chave: string | null = null;
  private mensagensAnunciadas = 0;

  // Chamado ao entrar (ou trocar de conta): recupera o histórico guardado deste usuário.
  iniciarHistorico(usuarioId: number): void {
    this.chave = `habili.avisos.${usuarioId}`;
    try {
      const salvo = JSON.parse(localStorage.getItem(this.chave) ?? '[]');
      this.avisos.set(Array.isArray(salvo) ? salvo.slice(0, MAX_AVISOS) : []);
    } catch {
      this.avisos.set([]);
    }
  }

  private guardar(): void {
    if (!this.chave) return;
    try { localStorage.setItem(this.chave, JSON.stringify(this.avisos())); } catch { /* sem armazenamento: o histórico vale só nesta sessão */ }
  }

  // Cria o aviso (histórico + aviso lateral). Mais novo primeiro.
  avisar(dados: Pick<Aviso, 'tipo' | 'titulo' | 'texto' | 'link'>): void {
    const aviso: Aviso = { ...dados, id: `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`, criadoEm: new Date().toISOString(), lida: false };
    this.avisos.update((l) => [aviso, ...l].slice(0, MAX_AVISOS));
    this.guardar();
    this.toasts.update((l) => [aviso, ...l].slice(0, 3));
    setTimeout(() => this.dispensar(aviso.id), DURACAO_TOAST_MS);
  }

  dispensar(id: string): void { this.toasts.update((l) => l.filter((t) => t.id !== id)); }

  marcarLida(id: string): void {
    this.avisos.update((l) => l.map((a) => (a.id === id ? { ...a, lida: true } : a)));
    this.guardar();
  }

  marcarTodasLidas(): void {
    this.avisos.update((l) => l.map((a) => ({ ...a, lida: true })));
    this.guardar();
  }

  limparHistorico(): void {
    this.avisos.set([]);
    this.toasts.set([]);
    this.guardar();
  }

  // Compara o resumo novo com o que já foi anunciado e cria os avisos que faltam.
  anunciar(resumo: ResumoNotificacoes, ehPrestador: boolean): void {
    if (ehPrestador && this.precisaAvisar(resumo)) {
      const n = resumo.pedidosNovos;
      this.avisar({ tipo: 'pedido', titulo: 'Nova solicitação', texto: n === 1 ? 'Você tem 1 nova solicitação de serviço!' : `Você tem ${n} novas solicitações de serviço!`, link: '/pedidos/recebidos' });
    }
    const m = resumo.mensagensNaoLidas ?? 0;
    if (m > this.mensagensAnunciadas) {
      this.avisar({ tipo: 'mensagem', titulo: 'Nova mensagem', texto: m === 1 ? 'Você tem 1 mensagem não lida.' : `Você tem ${m} mensagens não lidas.`, link: null });
    }
    this.mensagensAnunciadas = m;
  }

  // Maior quantidade de novos pedidos já anunciada no aviso; só avisa de novo quando passa dela.
  private ultimoAvisado = 0;

  carregar(): Observable<ResumoNotificacoes> {
    return this.http.get<ResumoNotificacoes>(`${this.url}/resumo`, this.silencioso).pipe(tap((r) => this.resumo.set(r)));
  }

  marcarVistos(): Observable<void> {
    return this.http.post<void>(`${this.url}/pedidos-vistos`, {}, this.silencioso).pipe(
      tap(() => {
        this.ultimoAvisado = 0;
        this.resumo.update((r) => r && { ...r, pedidosNovos: 0, pedidosNovosIds: [] });
      }),
    );
  }

  // true quando há novos pedidos ainda não anunciados.
  precisaAvisar(resumo: ResumoNotificacoes): boolean {
    if (resumo.pedidosNovos > this.ultimoAvisado) {
      this.ultimoAvisado = resumo.pedidosNovos;
      return true;
    }
    this.ultimoAvisado = resumo.pedidosNovos;
    return false;
  }

  limpar(): void {
    this.resumo.set(null);
    this.ultimoAvisado = 0;
    this.mensagensAnunciadas = 0;
    this.chave = null;
    this.avisos.set([]);
    this.toasts.set([]);
  }
}
