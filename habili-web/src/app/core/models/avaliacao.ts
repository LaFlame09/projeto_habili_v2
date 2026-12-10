// Modelos das avaliações (back: AvaliacaoRecurso).
export type CriterioAvaliacao =
  | 'QUALIDADE' | 'PONTUALIDADE' | 'COMUNICACAO' | 'ORGANIZACAO' | 'CUSTO_BENEFICIO'
  | 'RESPEITO' | 'CUMPRIMENTO_COMBINADOS' | 'COLABORACAO';

export type TipoAvaliacao = 'CLIENTE_AVALIA_PRESTADOR' | 'PRESTADOR_AVALIA_CLIENTE';

export const NOME_CRITERIO: Record<CriterioAvaliacao, string> = {
  QUALIDADE: 'Qualidade do serviço',
  PONTUALIDADE: 'Pontualidade',
  COMUNICACAO: 'Comunicação',
  ORGANIZACAO: 'Organização e limpeza',
  CUSTO_BENEFICIO: 'Custo-benefício',
  RESPEITO: 'Respeito',
  CUMPRIMENTO_COMBINADOS: 'Cumprimento do combinado',
  COLABORACAO: 'Colaboração',
};

export type NotasAvaliacao = Partial<Record<CriterioAvaliacao, number>>;

export interface Avaliacao {
  id: number;
  contratacaoId: number;
  tipo: TipoAvaliacao;
  servico: string;
  autor: { id: number; nome: string; fotoUrl?: string | null };
  notas: NotasAvaliacao;
  notaGeral: number;
  comentario: string | null;
  resposta: string | null;
  respostaEm: string | null;
  criadoEm: string;
  fotos: string[];
}

export interface MinhaAvaliacao {
  podeAvaliar: boolean;
  motivo: string | null;
  tipo: TipoAvaliacao;
  criterios: CriterioAvaliacao[];
  minha: Avaliacao | null;
  daOutraParte: Avaliacao | null;
  aguardandoOutraParte: boolean;
  liberadaEm: string | null;
}

export interface ResumoAvaliacoes {
  notaMedia: number | null;
  total: number;
  mediasPorCriterio: NotasAvaliacao;
}

export interface AvaliacoesDoProfissional {
  resumo: ResumoAvaliacoes;
  avaliacoes: Avaliacao[];
}

export interface NivelProfissionalDetalhe {
  atual: { numero: number; nome: string };
  proximo: { numero: number; nome: string } | null;
  requisitos: { descricao: string; atual: number; necessario: number; cumprido: boolean }[];
  escada: { numero: number; nome: string; concluidas: number; avaliacoes: number; nota: number; taxaPct: number }[];
  indicadores: { concluidas: number; canceladasPeloPrestador: number; avaliacoes: number; notaMedia: number; taxaConclusaoPct: number };
}
