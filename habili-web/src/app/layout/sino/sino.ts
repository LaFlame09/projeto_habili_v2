import { Component, ElementRef, HostListener, inject, input, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Aviso, Notificacoes } from '../../core/services/notificacoes';
import { Chat } from '../../core/services/chat';

// Sininho do menu: mostra quantas notificações não foram lidas e abre a lista com todas elas.
@Component({
  selector: 'app-sino',
  standalone: false,
  templateUrl: './sino.html',
  styleUrl: './sino.scss',
})
export class Sino {
  protected readonly notificacoes = inject(Notificacoes);
  private readonly chat = inject(Chat);
  private readonly router = inject(Router);
  private readonly ref = inject(ElementRef<HTMLElement>);

  /** onde o painel abre: "cabecalho" (embaixo do sino, à direita) ou "lateral" (ao lado do menu) */
  readonly posicao = input<'cabecalho' | 'lateral'>('cabecalho');
  protected readonly aberto = signal(false);

  protected alternar(): void { this.aberto.update((a) => !a); }

  protected abrir(a: Aviso): void {
    this.notificacoes.marcarLida(a.id);
    this.aberto.set(false);
    if (a.link) this.router.navigateByUrl(a.link);
    else this.chat.abrir();
  }

  @HostListener('document:keydown.escape')
  protected aoEsc(): void { this.aberto.set(false); }

  @HostListener('document:click', ['$event'])
  protected aoClicarFora(e: Event): void {
    if (this.aberto() && !this.ref.nativeElement.contains(e.target as Node)) this.aberto.set(false);
  }
}
