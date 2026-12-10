import { Component, computed, input, signal } from '@angular/core';
import { urlArquivo } from '../../core/utils/arquivo';

// Foto de perfil redonda; sem foto (ou se ela falhar ao carregar) mostra as iniciais do nome.
@Component({
  selector: 'app-avatar',
  standalone: false,
  template: `
    <span class="avatar" [class.mini]="tamanho() === 'mini'" [class.medio]="tamanho() === 'medio'" [class.grande]="tamanho() === 'grande'" [class.limao]="limao()">
      @if (src(); as s) {
        <img [src]="s" [alt]="'Foto de ' + nome()" loading="lazy" (error)="falhou.set(true)" />
      } @else {
        {{ iniciais() }}
      }
    </span>
  `,
  styles: `:host { display: inline-flex; flex: none; }`,
})
export class Avatar {
  readonly nome = input<string | null | undefined>('');
  readonly fotoUrl = input<string | null | undefined>(null);
  readonly tamanho = input<'' | 'mini' | 'medio' | 'grande'>('');
  readonly limao = input(false);

  protected readonly falhou = signal(false);
  protected readonly src = computed(() => (this.falhou() ? null : urlArquivo(this.fotoUrl())));
  protected readonly iniciais = computed(() => {
    const partes = (this.nome() ?? '').trim().split(/\s+/).filter(Boolean);
    if (!partes.length) return '?';
    return (partes[0][0] + (partes.length > 1 ? partes[partes.length - 1][0] : '')).toUpperCase();
  });
}
