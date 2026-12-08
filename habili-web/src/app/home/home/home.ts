import { Component, inject, OnInit, signal } from '@angular/core';
import { Router } from '@angular/router';
import { GRUPOS } from '../../core/utils/grupos-categorias';

// Página inicial: vitrine com busca, grupos de categorias e diferenciais.
@Component({
  selector: 'app-home',
  standalone: false,
  styleUrl: './home.scss',
  templateUrl: './home.html',
})
export class Home implements OnInit {
  private readonly router = inject(Router);
  protected readonly grupos = GRUPOS;
  protected readonly termo = signal('');

  ngOnInit(): void {
    document.title = 'HABILI · Talento que conecta';
  }

  buscar(evento: Event): void {
    evento.preventDefault();
    const busca = this.termo().trim();
    this.router.navigate(['/servicos'], { queryParams: busca ? { busca } : {} });
  }
}
