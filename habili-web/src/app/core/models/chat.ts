import { TipoCobranca } from './servico';

// Modelos do chat (back: ChatRecurso).
export interface PessoaChat { id: number; nome: string; fotoUrl: string | null; cidade: string | null; uf: string | null; prestador: boolean; }
export interface ServicoMarcado { id: number; titulo: string; preco: number; tipoCobranca: TipoCobranca; prestador: string; }
export interface Mensagem { id: number; autorId: number; texto: string; servico: ServicoMarcado | null; criadoEm: string; }
export interface Conversa { id: number; outro: PessoaChat; ultima: Mensagem | null; naoLidas: number; atualizadaEm: string; }
