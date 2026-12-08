import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Profissional } from '../models/profissional';

@Service()
export class ProfissionalApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/prestadores`;

  listar(): Observable<Profissional[]> { return this.http.get<Profissional[]>(this.url); }
  buscar(id: number): Observable<Profissional> { return this.http.get<Profissional>(`${this.url}/${id}`); }
}
