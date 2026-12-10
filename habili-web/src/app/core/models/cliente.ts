// Perfil público do cliente (back: ClientePublicoRecurso).
export interface ClientePerfil {
  usuarioId: number;
  nome: string;
  fotoUrl: string | null;
  cidade: string | null;
  uf: string | null;
  desde: string;
  contratacoesConcluidas: number;
  cancelamentos: number;
  notaMedia: number | null;
  totalAvaliacoes: number;
  nivelNumero: number;
  nivel: string;
  tambemPrestador: boolean;
}
