import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  Andamento, DisputaDetalhe, Disputa, EtapaAndamento, LinhaDoTempo, MotivoDisputa, PassoHistorico, SituacaoDisputa,
} from '../models/acompanhamento';

// Histórico de propostas, andamento do serviço (TRACK) e disputas (RESOLVE).
@Service()
export class AcompanhamentoApi {
  private readonly http = inject(HttpClient);
  private readonly url = environment.apiUrl;

  historico(id: number): Observable<PassoHistorico[]> {
    return this.http.get<PassoHistorico[]>(`${this.url}/contratacoes/${id}/historico`);
  }
  andamento(id: number): Observable<LinhaDoTempo> {
    return this.http.get<LinhaDoTempo>(`${this.url}/contratacoes/${id}/andamento`);
  }
  registrar(id: number, etapa: EtapaAndamento, nota: string): Observable<Andamento> {
    return this.http.post<Andamento>(`${this.url}/contratacoes/${id}/andamento`, { etapa, nota });
  }
  disputa(id: number): Observable<SituacaoDisputa> {
    return this.http.get<SituacaoDisputa>(`${this.url}/contratacoes/${id}/disputa`);
  }
  abrirDisputa(id: number, motivo: MotivoDisputa, descricao: string): Observable<DisputaDetalhe> {
    return this.http.post<DisputaDetalhe>(`${this.url}/contratacoes/${id}/disputa`, { motivo, descricao });
  }
  mensagem(id: number, texto: string): Observable<DisputaDetalhe> {
    return this.http.post<DisputaDetalhe>(`${this.url}/contratacoes/${id}/disputa/mensagens`, { texto });
  }
  // só ADMIN
  disputasAbertas(): Observable<Disputa[]> { return this.http.get<Disputa[]>(`${this.url}/disputas`); }
  detalheDisputa(id: number): Observable<DisputaDetalhe> { return this.http.get<DisputaDetalhe>(`${this.url}/disputas/${id}`); }
  resolver(id: number, resolucao: string): Observable<DisputaDetalhe> {
    return this.http.put<DisputaDetalhe>(`${this.url}/disputas/${id}/resolucao`, { resolucao });
  }
}
