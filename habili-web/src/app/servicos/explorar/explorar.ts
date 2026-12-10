import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { map } from 'rxjs';
import { Categoria } from '../../core/models/categoria';
import { NOME_COBRANCA, Servico, TipoCobranca } from '../../core/models/servico';
import { CategoriaApi } from '../../core/services/categoria-api';
import { ServicoApi } from '../../core/services/servico-api';
import { GRUPOS, GRUPO_OUTROS, grupoDaCategoria } from '../../core/utils/grupos-categorias';

const FAIXAS = [
  { chave: '', nome: 'Qualquer preço', min: 0, max: Infinity },
  { chave: 'ate100', nome: 'Até R$ 100', min: 0, max: 100 },
  { chave: '100a200', nome: 'R$ 100 a R$ 200', min: 100, max: 200 },
  { chave: 'mais200', nome: 'Acima de R$ 200', min: 200, max: Infinity },
];

const ORDENS = [
  { chave: '', nome: 'Mais relevantes' },
  { chave: 'menor', nome: 'Menor preço' },
  { chave: 'maior', nome: 'Maior preço' },
  { chave: 'recentes', nome: 'Mais recentes' },
];

function simples(t: string): string {
  return t.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();
}

// "Explore serviços": busca, grupos de categorias, filtro de preço e grade de serviços (GET /servicos).
@Component({
  selector: 'app-explorar',
  standalone: false,
  styleUrl: './explorar.scss',
  templateUrl: './explorar.html',
})
export class Explorar implements OnInit {
  private readonly servicoApi = inject(ServicoApi);
  private readonly categoriaApi = inject(CategoriaApi);
  private readonly router = inject(Router);
  private readonly rota = inject(ActivatedRoute);

  protected readonly grupos = [...GRUPOS, GRUPO_OUTROS];
  protected readonly faixas = FAIXAS;

  protected readonly servicos = signal<Servico[]>([]);
  protected readonly categorias = signal<Categoria[]>([]);
  protected readonly carregando = signal(true);
  protected readonly erro = signal(false);
  protected readonly filtrosAbertos = signal(false);

  private readonly params = toSignal(this.rota.queryParamMap.pipe(map((p) => ({ busca: p.get('busca') ?? '', grupo: p.get('grupo') ?? '' }))), { initialValue: { busca: '', grupo: '' } });
  protected readonly busca = computed(() => this.params().busca);
  protected readonly grupo = computed(() => this.params().grupo);
  protected readonly categoriaId = signal<number | null>(null);
  protected readonly faixa = signal('');
  protected readonly ordens = ORDENS;
  protected readonly tipos = Object.entries(NOME_COBRANCA).map(([chave, nome]) => ({ chave: chave as TipoCobranca, nome }));
  protected readonly tipo = signal<TipoCobranca | ''>('');
  protected readonly ordem = signal('');
  protected readonly verificados = signal(false);
  protected readonly cidade = signal('');

  // Quantos filtros do painel estão ligados (aparece na bolinha do botão "Filtros").
  protected readonly filtrosAtivos = computed(
    () => [this.faixa() !== '', this.tipo() !== '', this.ordem() !== '', this.verificados(), this.cidade().trim() !== ''].filter(Boolean).length,
  );

  // Categorias de primeiro nível do grupo escolhido (chips de refinamento).
  protected readonly categoriasDoGrupo = computed(() => {
    const g = this.grupo();
    return g ? this.categorias().filter((c) => c.categoriaPaiId == null && grupoDaCategoria(c.nome).chave === g) : [];
  });

  protected readonly filtrados = computed(() => {
    const termo = simples(this.busca().trim());
    const g = this.grupo();
    const cat = this.categoriaId();
    const faixa = FAIXAS.find((f) => f.chave === this.faixa()) ?? FAIXAS[0];
    const tipo = this.tipo();
    const cidade = simples(this.cidade().trim());
    const lista = this.servicos().filter((s) => {
      if (g && grupoDaCategoria(s.categoria.nome).chave !== g) return false;
      if (tipo && s.tipoCobranca !== tipo) return false;
      if (this.verificados() && !s.prestador.verificado) return false;
      if (cidade && !simples(`${s.prestador.cidade ?? ''} ${s.prestador.uf ?? ''}`).includes(cidade)) return false;
      if (cat != null && s.categoria.id !== cat) return false;
      if (s.preco < faixa.min || s.preco > faixa.max) return false;
      if (!termo) return true;
      return simples(`${s.titulo} ${s.descricao ?? ''} ${s.categoria.nome} ${s.subcategoria.nome} ${s.prestador.nome}`).includes(termo);
    });
    switch (this.ordem()) {
      case 'menor': return [...lista].sort((a, b) => a.preco - b.preco);
      case 'maior': return [...lista].sort((a, b) => b.preco - a.preco);
      case 'recentes': return [...lista].sort((a, b) => (b.criadoEm ?? '').localeCompare(a.criadoEm ?? ''));
      default: return lista;
    }
  });

  protected readonly nomeGrupo = computed(() => this.grupos.find((g) => g.chave === this.grupo())?.nome ?? '');

  ngOnInit(): void {
    document.title = 'Explore serviços · HABILI';
    this.carregar();
    this.categoriaApi.listar().subscribe({ next: (c) => this.categorias.set(c), error: () => undefined });
  }

  carregar(): void {
    this.carregando.set(true);
    this.erro.set(false);
    this.servicoApi.listar().subscribe({
      next: (s) => { this.servicos.set(s); this.carregando.set(false); },
      error: () => { this.erro.set(true); this.carregando.set(false); },
    });
  }

  buscar(evento: Event, texto: string): void {
    evento.preventDefault();
    this.navegar({ busca: texto.trim() || null });
  }

  escolherGrupo(chave: string): void {
    this.categoriaId.set(null);
    this.navegar({ grupo: chave || null });
  }

  limpar(): void {
    this.categoriaId.set(null);
    this.limparPainel();
    this.router.navigate(['/servicos']);
  }

  // Zera só os filtros do painel (preço, tipo, ordem, verificados e cidade).
  limparPainel(): void {
    this.faixa.set('');
    this.tipo.set('');
    this.ordem.set('');
    this.verificados.set(false);
    this.cidade.set('');
  }

  private navegar(novos: Record<string, string | null>): void {
    this.router.navigate(['/servicos'], { queryParams: novos, queryParamsHandling: 'merge' });
  }
}
