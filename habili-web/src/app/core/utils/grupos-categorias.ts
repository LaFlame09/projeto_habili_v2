// Grupos exibidos na vitrine (Construção, Design...). O back guarda categorias por ofício;
// aqui cada categoria é associada a um grupo pelo nome. O que não casar cai em "Outros".
export interface GrupoCategoria {
  chave: string;
  nome: string;
  icone: string;
  palavras: string[];
}

export const GRUPOS: GrupoCategoria[] = [
  { chave: 'construcao', nome: 'Construção', icone: 'construction', palavras: ['pedreiro', 'pintor', 'encanador', 'eletricista', 'marceneiro', 'carpinteiro', 'gesseiro', 'drywall', 'vidraceiro', 'serralheiro', 'climatiza', 'construc', 'obra'] },
  { chave: 'design', nome: 'Design', icone: 'draw', palavras: ['design', 'logo', 'ilustra', 'identidade', 'grafic'] },
  { chave: 'tecnologia', nome: 'Tecnologia', icone: 'memory', palavras: ['tecnolog', 'desenvolv', 'site', 'software', 'informatica', 'ti ', 'suporte tec', 'program'] },
  { chave: 'beleza', nome: 'Beleza', icone: 'spa', palavras: ['beleza', 'cabelo', 'cabeleire', 'manicure', 'maquia', 'barbe', 'estetic'] },
  { chave: 'limpeza', nome: 'Limpeza', icone: 'cleaning_services', palavras: ['limpeza', 'diarista', 'faxina', 'higieniza'] },
  { chave: 'gerais', nome: 'Serviços Gerais', icone: 'home_repair_service', palavras: ['marido de aluguel', 'gerais', 'jardin', 'mudanc', 'chaveiro', 'montagem'] },
];

export const GRUPO_OUTROS: GrupoCategoria = { chave: 'outros', nome: 'Outros', icone: 'more_horiz', palavras: [] };

function simples(t: string): string {
  return t.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();
}

export function grupoDaCategoria(nomeCategoria: string): GrupoCategoria {
  const nome = simples(nomeCategoria);
  // "Limpeza" de ar-condicionado fica em Climatização (Construção) porque a categoria é Climatização.
  return GRUPOS.find((g) => g.palavras.some((p) => nome.includes(p))) ?? GRUPO_OUTROS;
}
