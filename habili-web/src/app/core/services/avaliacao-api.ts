import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  Avaliacao, AvaliacoesDoProfissional, MinhaAvaliacao, NivelProfissionalDetalhe, NotasAvaliacao,
} from '../models/avaliacao';

@Service()
export class AvaliacaoApi {
  private readonly http = inject(HttpClient);
  private readonly url = environment.apiUrl;

  minha(contratacaoId: number): Observable<MinhaAvaliacao> {
    return this.http.get<MinhaAvaliacao>(`${this.url}/contratacoes/${contratacaoId}/avaliacoes`);
  }
  criar(contratacaoId: number, notas: NotasAvaliacao, comentario: string): Observable<Avaliacao> {
    return this.http.post<Avaliacao>(`${this.url}/contratacoes/${contratacaoId}/avaliacoes`, { notas, comentario });
  }
  pendentes(): Observable<number[]> { return this.http.get<number[]>(`${this.url}/avaliacoes/pendentes`); }
  responder(avaliacaoId: number, texto: string): Observable<Avaliacao> {
    return this.http.put<Avaliacao>(`${this.url}/avaliacoes/${avaliacaoId}/resposta`, { texto });
  }
  doProfissional(id: number): Observable<AvaliacoesDoProfissional> {
    return this.http.get<AvaliacoesDoProfissional>(`${this.url}/prestadores/${id}/avaliacoes`);
  }
  nivel(id: number): Observable<NivelProfissionalDetalhe> {
    return this.http.get<NivelProfissionalDetalhe>(`${this.url}/prestadores/${id}/nivel`);
  }
}
