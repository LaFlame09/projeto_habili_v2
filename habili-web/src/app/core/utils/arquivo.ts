import { environment } from '../../../environments/environment';

// O back devolve caminhos relativos como "/arquivos/abc.jpg"; aqui viram a URL completa da API.
export function urlArquivo(caminho: string | null | undefined): string | null {
  if (!caminho) return null;
  return /^https?:\/\//.test(caminho) ? caminho : `${environment.apiUrl}${caminho}`;
}
