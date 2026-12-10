// PrestadorPublicoResposta no back (GET /prestadores e /prestadores/{id}). Público, sem dados sensíveis.
export interface Profissional {
  id: number;
  usuarioId: number;
  nome: string;
  cidade: string | null;
  uf: string | null;
  biografia: string | null;
  raioAtendimentoKm: number | null;
  agendaCheia: boolean;
  verificado: boolean;
  categorias: string[];
  menorPreco: number | null;
  tipoCobrancaMenorPreco: 'POR_HORA' | 'POR_DIA' | 'POR_M2' | 'POR_TRABALHO' | null;
  servicosAtivos: number;
  servicosConcluidos: number;
  desde: string;
  notaMedia: number | null;
  totalAvaliacoes: number;
  nivelNumero: number;
  nivel: string;
  fotoUrl?: string | null;
}
