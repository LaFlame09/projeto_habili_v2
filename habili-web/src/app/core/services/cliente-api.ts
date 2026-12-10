import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AvaliacoesDoProfissional, NivelProfissionalDetalhe } from '../models/avaliacao';
import { ClientePerfil } from '../models/cliente';

// Reputação do cliente: o que os prestadores disseram sobre ele.
@Service()
export class ClienteApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/clientes`;

  perfil(id: number): Observable<ClientePerfil> { return this.http.get<ClientePerfil>(`${this.url}/${id}/perfil`); }
  avaliacoes(id: number): Observable<AvaliacoesDoProfissional> { return this.http.get<AvaliacoesDoProfissional>(`${this.url}/${id}/avaliacoes`); }
  nivel(id: number): Observable<NivelProfissionalDetalhe> { return this.http.get<NivelProfissionalDetalhe>(`${this.url}/${id}/nivel`); }
}
