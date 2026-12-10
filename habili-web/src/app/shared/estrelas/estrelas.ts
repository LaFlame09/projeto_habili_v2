import { Component, computed, input } from '@angular/core';

// Estrelas somente de leitura (nota de 0 a 5, com frações) e, opcionalmente, o total de avaliações.
@Component({
  selector: 'app-estrelas',
  standalone: false,
  template: `
    @if (nota() != null) {
      <span class="estrelas" role="img" [attr.aria-label]="'Nota ' + texto() + ' de 5'">
        <span class="fundo">★★★★★</span>
        <span class="frente" [style.width.%]="percentual()">★★★★★</span>
      </span>
      <strong class="valor">{{ texto() }}</strong>
      @if (total() != null) { <span class="total">({{ total() }})</span> }
    } @else {
      <span class="sem">Novo na HABILI</span>
    }
  `,
  styles: `
    :host { display: inline-flex; align-items: center; gap: 6px; font-size: 13px; line-height: 1; }
    .estrelas { position: relative; display: inline-block; letter-spacing: 1px; font-size: 1.15em; }
    .fundo { color: #D5DCEB; }
    .frente { position: absolute; inset: 0 auto 0 0; overflow: hidden; white-space: nowrap; color: #F5B301; }
    .valor { color: var(--hb-marinho, #101D35); }
    .total, .sem { color: var(--hb-suave, #5B6B88); }
  `,
})
export class Estrelas {
  readonly nota = input<number | null | undefined>(null);
  readonly total = input<number | null>(null);

  protected readonly percentual = computed(() => Math.max(0, Math.min(100, ((this.nota() ?? 0) / 5) * 100)));
  protected readonly texto = computed(() => (this.nota() ?? 0).toFixed(1).replace('.', ','));
}
