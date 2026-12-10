import { Component, inject, input, OnInit, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { mensagemDoErro } from '../../core/interceptors/erro-interceptor';
import { MinhaAvaliacao, NOME_CRITERIO, CriterioAvaliacao, NotasAvaliacao } from '../../core/models/avaliacao';
import { FotosApi } from '../../core/services/fotos-api';
import { urlArquivo } from '../../core/utils/arquivo';
import { AvaliacaoApi } from '../../core/services/avaliacao-api';

// Avaliação de um pedido concluído (cliente avalia o prestador e o prestador avalia o cliente).
// GET/POST /contratacoes/{id}/avaliacoes. A nota do cliente só fica pública quando as duas partes avaliam ou após 14 dias.
@Component({
  selector: 'app-avaliar-pedido',
  standalone: false,
  styleUrl: './avaliar-pedido.scss',
  templateUrl: './avaliar-pedido.html',
})
export class AvaliarPedido implements OnInit {
  private readonly api = inject(AvaliacaoApi);
  private readonly fotosApi = inject(FotosApi);
  protected readonly fotos = signal<{ arquivo: File; previa: string }[]>([]);
  protected readonly url = urlArquivo;
  protected readonly ampliar = signal<{ lista: { url: string }[]; indice: number } | null>(null);

  readonly pedidoId = input.required<number>();

  protected readonly nomes = NOME_CRITERIO;
  protected readonly estado = signal<MinhaAvaliacao | null>(null);
  protected readonly aberto = signal(false);
  protected readonly enviando = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly notas = signal<NotasAvaliacao>({});
  protected comentario = '';
  protected readonly valores = [1, 2, 3, 4, 5];

  ngOnInit(): void {
    this.api.minha(this.pedidoId()).subscribe({ next: (e) => this.estado.set(e), error: () => undefined });
  }

  protected nota(c: CriterioAvaliacao): number { return this.notas()[c] ?? 0; }

  protected escolher(c: CriterioAvaliacao, valor: number): void {
    this.notas.update((n) => ({ ...n, [c]: valor }));
  }

  protected completo(): boolean {
    const e = this.estado();
    return !!e && e.criterios.every((c) => this.nota(c) > 0);
  }

  protected readonly abrir = (url: string): { url: string } => ({ url });

  protected escolherFotos(evento: Event): void {
    const input = evento.target as HTMLInputElement;
    const novas = Array.from(input.files ?? []);
    input.value = '';
    const validas = novas.filter((f) => f.size <= 5 * 1024 * 1024);
    this.erro.set(validas.length < novas.length ? 'Algumas fotos passam de 5 MB e foram ignoradas.' : null);
    const livres = 3 - this.fotos().length;
    const novas3 = validas.slice(0, Math.max(0, livres)).map((arquivo) => ({ arquivo, previa: URL.createObjectURL(arquivo) }));
    this.fotos.update((atuais) => [...atuais, ...novas3]);
  }

  protected tirarFoto(i: number): void {
    const f = this.fotos()[i];
    if (f) URL.revokeObjectURL(f.previa);
    this.fotos.update((lista) => lista.filter((_, idx) => idx !== i));
  }

  // As fotos sobem uma a uma depois que a avaliação existe; se alguma falhar, a avaliação continua valendo.
  private enviarFotos(avaliacaoId: number): void {
    const fila = this.fotos().map((f) => f.arquivo);
    const proxima = (): void => {
      const arquivo = fila.shift();
      if (!arquivo) { this.concluirEnvio(); return; }
      this.fotosApi.fotoDaAvaliacao(avaliacaoId, arquivo).subscribe({ next: proxima, error: () => { this.erro.set('A avaliação foi enviada, mas uma foto não pôde ser anexada.'); this.concluirEnvio(); } });
    };
    proxima();
  }

  private concluirEnvio(): void {
    this.enviando.set(false);
    this.aberto.set(false);
    this.fotos().forEach((f) => URL.revokeObjectURL(f.previa));
    this.fotos.set([]);
    this.api.minha(this.pedidoId()).subscribe((e) => this.estado.set(e));
  }

  protected enviar(): void {
    if (!this.completo()) { this.erro.set('Dê uma nota de 1 a 5 em todos os critérios.'); return; }
    this.erro.set(null);
    this.enviando.set(true);
    this.api.criar(this.pedidoId(), this.notas(), this.comentario.trim()).subscribe({
      next: (criada) => this.enviarFotos(criada.id),
      error: (e: unknown) => { this.enviando.set(false); this.erro.set(e instanceof HttpErrorResponse ? mensagemDoErro(e) : 'Não foi possível enviar.'); },
    });
  }
}
