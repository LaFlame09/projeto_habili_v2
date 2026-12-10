import { Component, computed, HostListener, input, output, signal } from '@angular/core';
import { urlArquivo } from '../../core/utils/arquivo';

export interface FotoGaleria { url: string; legenda?: string | null; }

// Visualizador de fotos em tela cheia: amplia a imagem e passa para a próxima/anterior
// (botões, setas do teclado ou deslizando no celular). Esc ou clique fora fecha.
@Component({
  selector: 'app-lightbox',
  standalone: false,
  styleUrl: './lightbox.scss',
  template: `
    @if (atual(); as foto) {
      <div class="fundo" role="dialog" aria-modal="true" aria-label="Galeria de fotos" (click)="fechar.emit()"
           (touchstart)="inicioToque($event)" (touchend)="fimToque($event)">
        <button type="button" class="fechar" aria-label="Fechar" (click)="fechar.emit(); $event.stopPropagation()">
          <span class="material-symbols-outlined">close</span>
        </button>
        @if (fotos().length > 1) {
          <button type="button" class="seta esq" aria-label="Foto anterior" (click)="anterior(); $event.stopPropagation()">
            <span class="material-symbols-outlined">chevron_left</span>
          </button>
          <button type="button" class="seta dir" aria-label="Próxima foto" (click)="proxima(); $event.stopPropagation()">
            <span class="material-symbols-outlined">chevron_right</span>
          </button>
        }
        <figure (click)="$event.stopPropagation()">
          <img [src]="url(foto.url)" [alt]="foto.legenda || 'Foto ' + (indice() + 1)" />
          <figcaption>
            @if (foto.legenda) { <span>{{ foto.legenda }}</span> }
            @if (fotos().length > 1) { <small>{{ indice() + 1 }} / {{ fotos().length }}</small> }
          </figcaption>
        </figure>
      </div>
    }
  `,
})
export class Lightbox {
  readonly fotos = input.required<FotoGaleria[]>();
  readonly inicio = input<number | null>(null); // índice aberto; null = fechado
  readonly fechar = output<void>();

  private readonly deslocamento = signal(0);
  private toqueX = 0;
  protected readonly url = urlArquivo;

  protected readonly indice = computed(() => {
    const n = this.fotos().length;
    const base = this.inicio();
    if (base === null || n === 0) return 0;
    return (((base + this.deslocamento()) % n) + n) % n;
  });
  protected readonly atual = computed(() => (this.inicio() === null ? null : (this.fotos()[this.indice()] ?? null)));

  protected proxima(): void { this.deslocamento.update((d) => d + 1); }
  protected anterior(): void { this.deslocamento.update((d) => d - 1); }

  @HostListener('document:keydown', ['$event'])
  protected tecla(e: KeyboardEvent): void {
    if (this.inicio() === null) return;
    if (e.key === 'Escape') this.fechar.emit();
    else if (e.key === 'ArrowRight') this.proxima();
    else if (e.key === 'ArrowLeft') this.anterior();
  }

  protected inicioToque(e: TouchEvent): void { this.toqueX = e.changedTouches[0].clientX; }
  protected fimToque(e: TouchEvent): void {
    const dx = e.changedTouches[0].clientX - this.toqueX;
    if (Math.abs(dx) > 50) (dx < 0 ? this.proxima() : this.anterior());
  }
}
