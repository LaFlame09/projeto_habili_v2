import { HttpClient, HttpContext } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { SEM_AVISO_DE_ERRO } from '../interceptors/erro-interceptor';
import { Conversa, Mensagem, PessoaChat } from '../models/chat';

@Service()
export class ChatApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/conversas`;
  // as consultas periódicas não devem encher a tela de avisos de erro
  private readonly silencioso = { context: new HttpContext().set(SEM_AVISO_DE_ERRO, true) };

  conversas(): Observable<Conversa[]> { return this.http.get<Conversa[]>(this.url, this.silencioso); }
  abrir(usuarioId: number): Observable<Conversa> { return this.http.post<Conversa>(this.url, { usuarioId }); }
  mensagens(id: number, apos?: number): Observable<Mensagem[]> {
    const q = apos ? `?apos=${apos}` : '';
    return this.http.get<Mensagem[]>(`${this.url}/${id}/mensagens${q}`, this.silencioso);
  }
  enviar(id: number, texto: string, servicoId?: number | null): Observable<Mensagem> {
    return this.http.post<Mensagem>(`${this.url}/${id}/mensagens`, { texto, servicoId: servicoId ?? null });
  }
  lida(id: number): Observable<void> { return this.http.post<void>(`${this.url}/${id}/lida`, {}, this.silencioso); }
  pessoas(q: string): Observable<PessoaChat[]> {
    return this.http.get<PessoaChat[]>(`${this.url}/pessoas`, { params: { q }, ...this.silencioso });
  }
}
