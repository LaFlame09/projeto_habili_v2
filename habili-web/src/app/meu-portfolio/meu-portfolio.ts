import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { mensagemDoErro } from '../core/interceptors/erro-interceptor';
import { Auth } from '../core/services/auth';
import { FotoDeAvaliacao, FotosApi, ItemPortfolio } from '../core/services/fotos-api';
import { Prestador } from '../core/services/prestador';
import { urlArquivo } from '../core/utils/arquivo';

const MAXIMO = 12;

// Área "Portfólio" do prestador: adicionar, editar a legenda e excluir fotos de trabalhos,
// e escolher quais fotos enviadas por clientes nas avaliações entram no portfólio.
@Component({
  selector: 'app-meu-portfolio',
  standalone: false,
  templateUrl: './meu-portfolio.html',
  styleUrl: './meu-portfolio.scss',
})
export class MeuPortfolio implements OnInit {
  private readonly auth = inject(Auth);
  private readonly prestador = inject(Prestador);
  private readonly api = inject(FotosApi);

  protected readonly maximo = MAXIMO;
  protected readonly url = urlArquivo;
  protected readonly aba = signal<'trabalhos' | 'avaliacoes'>('trabalhos');
  protected readonly itens = signal<ItemPortfolio[] | null>(null);
  protected readonly fotosAvaliacoes = signal<FotoDeAvaliacao[] | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);
  protected readonly enviando = signal(false);
  protected readonly editando = signal<number | null>(null);
  protected readonly ampliar = signal<number | null>(null);
  protected legendaNova = '';
  protected legendaEdicao = '';

  protected readonly cheio = computed(() => (this.itens()?.length ?? 0) >= MAXIMO);
  protected readonly galeria = computed(() => (this.itens() ?? []).map((i) => ({ url: i.url, legenda: i.legenda })));
  protected readonly fotosAvaliacoesGaleria = computed(() => (this.fotosAvaliacoes() ?? []).map((f) => ({ url: f.url, legenda: `${f.autor} · ${f.servico}` })));
  protected readonly ampliarAvaliacao = signal<number | null>(null);

  private get usuarioId(): number { return this.auth.usuario()!.id; }

  ngOnInit(): void {
    document.title = 'Portfólio · HABILI';
    this.carregar();
  }

  protected carregar(): void {
    this.prestador.perfilId().subscribe({
      next: (id) => this.api.portfolio(id).subscribe({ next: (v) => this.itens.set(v), error: () => this.itens.set([]) }),
      error: () => this.itens.set([]),
    });
    this.api.fotosDeAvaliacoes(this.usuarioId).subscribe({ next: (v) => this.fotosAvaliacoes.set(v), error: () => this.fotosAvaliacoes.set([]) });
  }

  protected adicionar(evento: Event): void {
    const input = evento.target as HTMLInputElement;
    const arquivos = Array.from(input.files ?? []);
    input.value = '';
    if (!arquivos.length) return;
    this.erro.set(null);
    this.aviso.set(null);
    this.enviando.set(true);
    const legenda = this.legendaNova.trim();
    const fila = [...arquivos];
    const proximo = (): void => {
      const arquivo = fila.shift();
      if (!arquivo || this.cheio()) {
        this.enviando.set(false);
        if (arquivo) this.erro.set(`O portfólio aceita no máximo ${MAXIMO} fotos.`);
        return;
      }
      if (arquivo.size > 5 * 1024 * 1024) {
        this.erro.set(`"${arquivo.name}" passa de 5 MB e foi ignorada.`);
        proximo();
        return;
      }
      this.api.adicionarAoPortfolio(this.usuarioId, arquivo, arquivos.length === 1 ? legenda : '').subscribe({
        next: (item) => { this.itens.update((l) => [item, ...(l ?? [])]); proximo(); },
        error: (e: unknown) => { this.enviando.set(false); this.erro.set(e instanceof HttpErrorResponse ? mensagemDoErro(e) : 'Não foi possível enviar a foto.'); },
      });
    };
    proximo();
    this.legendaNova = '';
  }

  protected comecarEdicao(item: ItemPortfolio): void { this.editando.set(item.id); this.legendaEdicao = item.legenda ?? ''; }

  protected salvarLegenda(item: ItemPortfolio): void {
    this.api.editarLegenda(this.usuarioId, item.id, this.legendaEdicao.trim()).subscribe({
      next: (novo) => { this.itens.update((l) => (l ?? []).map((x) => (x.id === novo.id ? novo : x))); this.editando.set(null); },
      error: () => this.erro.set('Não foi possível salvar a legenda.'),
    });
  }

  protected excluir(item: ItemPortfolio): void {
    if (!confirm('Excluir esta foto do portfólio?')) return;
    this.api.removerDoPortfolio(this.usuarioId, item.id).subscribe({
      next: () => {
        this.itens.update((l) => (l ?? []).filter((x) => x.id !== item.id));
        this.fotosAvaliacoes.update((l) => (l ?? []).map((f) => (f.url === item.url ? { ...f, noPortfolio: false } : f)));
      },
      error: () => this.erro.set('Não foi possível excluir a foto.'),
    });
  }

  protected usarDeAvaliacao(foto: FotoDeAvaliacao): void {
    this.erro.set(null);
    this.api.adicionarDeAvaliacao(this.usuarioId, foto.avaliacaoId, foto.url).subscribe({
      next: (item) => {
        this.itens.update((l) => [item, ...(l ?? [])]);
        this.fotosAvaliacoes.update((l) => (l ?? []).map((f) => (f.url === foto.url ? { ...f, noPortfolio: true } : f)));
        this.aviso.set('Foto adicionada ao portfólio.');
      },
      error: (e: unknown) => this.erro.set(e instanceof HttpErrorResponse ? mensagemDoErro(e) : 'Não foi possível adicionar a foto.'),
    });
  }
}
