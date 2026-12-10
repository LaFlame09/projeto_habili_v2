import { HttpClient, HttpContext } from '@angular/common/http';
import { computed, inject, Service, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { SEM_AVISO_DE_ERRO } from '../interceptors/erro-interceptor';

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
  }
}
