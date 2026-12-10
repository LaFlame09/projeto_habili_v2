import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { Chat } from '../../core/services/chat';
import { Aviso, Notificacoes } from '../../core/services/notificacoes';

// Avisos laterais (toasts): aparecem no canto da tela por alguns segundos e ficam guardados no sininho.
@Component({
  selector: 'app-avisos',
  standalone: false,
  template: `
    <div class="avisos" aria-live="polite">
      @for (a of notificacoes.toasts(); track a.id) {
        <div class="aviso" role="status">
          <button type="button" class="corpo" (click)="abrir(a)">
            <span class="material-symbols-outlined">{{ a.tipo === 'mensagem' ? 'chat' : 'notifications_active' }}</span>
            <span class="txt"><strong>{{ a.titulo }}</strong><span>{{ a.texto }}</span></span>
          </button>
          <button type="button" class="x" aria-label="Fechar aviso" (click)="notificacoes.dispensar(a.id)"><span class="material-symbols-outlined">close</span></button>
        </div>
      }
    </div>
  `,
  styles: `
    .avisos { position: fixed; top: 76px; right: 16px; z-index: 70; display: grid; gap: 10px; width: min(340px, calc(100vw - 32px)); pointer-events: none; }
    .aviso { pointer-events: auto; display: flex; align-items: stretch; background: var(--hb-marinho); color: #fff; border-radius: 14px; border-left: 4px solid var(--hb-limao); box-shadow: 0 10px 30px rgba(16, 29, 53, .35); animation: entrar .25s ease-out; }
    .corpo { flex: 1; display: flex; gap: 10px; align-items: center; padding: 12px 8px 12px 14px; border: 0; background: none; color: inherit; font: inherit; text-align: left; cursor: pointer; min-width: 0; }
    .corpo > .material-symbols-outlined { color: var(--hb-limao); flex: none; }
    .txt { display: grid; gap: 2px; font-size: 13px; }
    .x { border: 0; background: none; color: rgba(255, 255, 255, .7); padding: 0 10px; cursor: pointer; &:hover { color: #fff; } .material-symbols-outlined { font-size: 18px; } }
    @keyframes entrar { from { opacity: 0; transform: translateX(24px); } to { opacity: 1; transform: none; } }
    @media (prefers-reduced-motion: reduce) { .aviso { animation: none; } }
  `,
})
export class Avisos {
  protected readonly notificacoes = inject(Notificacoes);
  private readonly router = inject(Router);
  private readonly chat = inject(Chat);

  protected abrir(a: Aviso): void {
    this.notificacoes.marcarLida(a.id);
    this.notificacoes.dispensar(a.id);
    if (a.link) this.router.navigateByUrl(a.link);
    else this.chat.abrir();
  }
}
