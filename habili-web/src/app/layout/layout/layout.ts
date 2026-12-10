import { Component, effect, inject, signal, untracked } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatSnackBar } from '@angular/material/snack-bar';
import { NavigationEnd, Router } from '@angular/router';
import { filter, map } from 'rxjs';
import { Auth } from '../../core/services/auth';
import { Notificacoes } from '../../core/services/notificacoes';
import { Prestador } from '../../core/services/prestador';

// Rotas da "área logada": usam menu lateral (desktop) em vez do cabeçalho público.
const AREA_LOGADA = ['/dashboard', '/pedidos', '/meus-servicos', '/minha-disponibilidade', '/minha-conta', '/favoritos', '/tornar-prestador', '/gestao-categorias', '/gestao-disputas', '/meu-portfolio'];

// App Shell: cabeçalho público, menu lateral da área logada, rodapé e barra inferior (celular).
@Component({
  selector: 'app-layout',
  standalone: false,
  styleUrl: './layout.scss',
  templateUrl: './layout.html',
})
export class Layout {
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);
  protected readonly auth = inject(Auth);
  protected readonly prestador = inject(Prestador);
  protected readonly notificacoes = inject(Notificacoes);
  protected readonly ano = new Date().getFullYear();
  protected readonly menuAberto = signal(false);

  // Clique em um link ou no botão Sair dentro da gaveta a fecha.
  protected aoClicarNaGaveta(e: Event): void {
    if ((e.target as HTMLElement).closest('a, button.sair')) this.menuAberto.set(false);
  }

  protected readonly url = toSignal(
    this.router.events.pipe(
      filter((e) => e instanceof NavigationEnd),
      map(() => this.router.url),
    ),
    { initialValue: this.router.url },
  );

  protected area(): boolean {
    const u = this.url();
    return AREA_LOGADA.some((p) => u === p || u.startsWith(p + '/') || u.startsWith(p + '?'));
  }

  // Telas de entrada (cadastro) ocupam a tela toda, sem cabeçalho nem rodapé.
  protected solo(): boolean {
    return this.url().startsWith('/clientes/cadastro');
  }

  constructor() {
    // Trocou de página: a gaveta do celular fecha.
    effect(() => { this.url(); untracked(() => this.menuAberto.set(false)); });
    // Ao entrar (ou trocar de conta), descobre se é prestador para montar o menu.
    effect(() => {
      if (this.auth.usuario()) {
        untracked(() => this.prestador.verificar().subscribe({ error: () => undefined }));
      }
    });
  }

  // Prestador logado: busca os avisos ao entrar e a cada minuto; novos pedidos viram um aviso na tela.
  private readonly avisos = effect((onCleanup) => {
    const usuario = this.auth.usuario();
    if (!usuario) {
      untracked(() => this.notificacoes.limpar());
      return;
    }
    untracked(() => this.notificacoes.iniciarHistorico(usuario.id));
    const buscar = () =>
      this.notificacoes.carregar().subscribe({
        next: (r) => this.notificacoes.anunciar(r, this.prestador.ehPrestador()),
        error: () => undefined,
      });
    untracked(buscar);
    const intervalo = setInterval(buscar, 60_000);
    onCleanup(() => clearInterval(intervalo));
  });

  sair(): void {
    this.auth.logout();
    this.snackBar.open('Você saiu da conta.', 'Fechar', { duration: 3000 });
    this.router.navigate(['/']);
  }
}
