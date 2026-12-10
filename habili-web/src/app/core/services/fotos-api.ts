import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Avaliacao } from '../models/avaliacao';
import { Usuario } from '../models/usuario';

export interface ItemPortfolio { id: number; url: string; legenda: string | null; origemAvaliacao: boolean; criadoEm: string; }
export interface FotoDeAvaliacao { avaliacaoId: number; url: string; autor: string; nota: number; servico: string; noPortfolio: boolean; }

// Uploads (multipart): foto de perfil, portfólio do prestador e fotos nas avaliações.
@Service()
export class FotosApi {
  private readonly http = inject(HttpClient);
  private readonly url = environment.apiUrl;

  private corpo(arquivo: File, legenda?: string): FormData {
    const f = new FormData();
    f.append('arquivo', arquivo);
    if (legenda) f.append('legenda', legenda);
    return f;
  }

  trocarFotoPerfil(usuarioId: number, arquivo: File): Observable<Usuario> {
    return this.http.put<Usuario>(`${this.url}/usuarios/${usuarioId}/foto`, this.corpo(arquivo));
  }
  removerFotoPerfil(usuarioId: number): Observable<Usuario> {
    return this.http.delete<Usuario>(`${this.url}/usuarios/${usuarioId}/foto`);
  }
  portfolio(prestadorId: number): Observable<ItemPortfolio[]> {
    return this.http.get<ItemPortfolio[]>(`${this.url}/prestadores/${prestadorId}/portfolio`);
  }
  adicionarAoPortfolio(usuarioId: number, arquivo: File, legenda: string): Observable<ItemPortfolio> {
    return this.http.post<ItemPortfolio>(`${this.url}/usuarios/${usuarioId}/prestador/portfolio`, this.corpo(arquivo, legenda));
  }
  removerDoPortfolio(usuarioId: number, itemId: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/usuarios/${usuarioId}/prestador/portfolio/${itemId}`);
  }
  editarLegenda(usuarioId: number, itemId: number, legenda: string): Observable<ItemPortfolio> {
    return this.http.put<ItemPortfolio>(`${this.url}/usuarios/${usuarioId}/prestador/portfolio/${itemId}`, { legenda });
  }
  fotosDeAvaliacoes(usuarioId: number): Observable<FotoDeAvaliacao[]> {
    return this.http.get<FotoDeAvaliacao[]>(`${this.url}/usuarios/${usuarioId}/prestador/portfolio/fotos-avaliacoes`);
  }
  adicionarDeAvaliacao(usuarioId: number, avaliacaoId: number, url: string): Observable<ItemPortfolio> {
    return this.http.post<ItemPortfolio>(`${this.url}/usuarios/${usuarioId}/prestador/portfolio/avaliacoes`, { avaliacaoId, url });
  }
  fotoDaAvaliacao(avaliacaoId: number, arquivo: File): Observable<Avaliacao> {
    return this.http.post<Avaliacao>(`${this.url}/avaliacoes/${avaliacaoId}/fotos`, this.corpo(arquivo));
  }
}
