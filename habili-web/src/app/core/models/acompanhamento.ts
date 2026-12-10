import { StatusContratacao } from './contratacao';

export interface PassoHistorico {
  id: number;
  statusAnterior: StatusContratacao | null;
  statusNovo: StatusContratacao;
  autor: { id: number; nome: string } | null;
  dataInicio: string;
  dataFim: string;
  horaInicio: string | null;
  horaFim: string | null;
  precoCombinado: number;
  motivo: string | null;
  criadoEm: string;
}

export type EtapaAndamento = 'A_CAMINHO' | 'INICIADO' | 'PAUSADO' | 'RETOMADO' | 'FINALIZADO';

export const NOME_ETAPA: Record<EtapaAndamento, string> = {
  A_CAMINHO: 'A caminho',
  INICIADO: 'Serviço iniciado',
  PAUSADO: 'Pausado',
  RETOMADO: 'Retomado',
  FINALIZADO: 'Serviço finalizado',
};

export interface Andamento { id: number; etapa: EtapaAndamento; nota: string | null; criadoEm: string; }
export interface LinhaDoTempo { etapas: Andamento[]; proximas: EtapaAndamento[]; }

export type MotivoDisputa = 'NAO_COMPARECEU' | 'SERVICO_INCOMPLETO' | 'QUALIDADE' | 'COBRANCA_DIVERGENTE' | 'COMPORTAMENTO' | 'OUTRO';

export const NOME_MOTIVO: Record<MotivoDisputa, string> = {
  NAO_COMPARECEU: 'Não compareceu',
  SERVICO_INCOMPLETO: 'Serviço incompleto',
  QUALIDADE: 'Qualidade abaixo do combinado',
  COBRANCA_DIVERGENTE: 'Cobrança divergente',
  COMPORTAMENTO: 'Comportamento inadequado',
  OUTRO: 'Outro',
};

export interface Pessoa { id: number; nome: string; }
export interface Disputa {
  id: number; contratacaoId: number; servico: string; cliente: Pessoa; prestador: Pessoa; abertaPor: Pessoa;
  motivo: MotivoDisputa; descricao: string; status: 'ABERTA' | 'RESOLVIDA'; resolucao: string | null;
  resolvidaEm: string | null; criadoEm: string;
}
export interface MensagemDisputa { id: number; autor: Pessoa; texto: string; criadoEm: string; }
export interface DisputaDetalhe { disputa: Disputa; mensagens: MensagemDisputa[]; }
export interface SituacaoDisputa { podeAbrir: boolean; motivoBloqueio: string | null; atual: DisputaDetalhe | null; }
