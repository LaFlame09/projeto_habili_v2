import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Profissional } from '../../core/models/profissional';
import { Servico, SUFIXO_COBRANCA } from '../../core/models/servico';
import { Favoritos } from '../../core/services/favoritos';
import { ProfissionalApi } from '../../core/services/profissional-api';
import { ServicoApi } from '../../core/services/servico-api';

// Perfil público do profissional: dados (GET /prestadores/{id}) e serviços dele (GET /servicos).
@Component({
  selector: 'app-perfil-profissional',
  standalone: false,
  styleUrl: './perfil.scss',
  templateUrl: './perfil.html',
})
export class PerfilProfissional implements OnInit {
  private readonly api = inject(ProfissionalApi);
  private readonly servicoApi = inject(ServicoApi);
  private readonly rota = inject(ActivatedRoute);
  private readonly router = inject(Router);
  protected readonly favoritos = inject(Favoritos);
  protected readonly sufixo = SUFIXO_COBRANCA;

  protected readonly perfil = signal<Profissional | null>(null);
  protected readonly servicos = signal<Servico[]>([]);
  protected readonly carregando = signal(true);
  protected readonly erro = signal<'nao-encontrado' | 'falha' | null>(null);
  protected readonly aba = signal<'sobre' | 'servicos'>('sobre');

  protected readonly anosNaPlataforma = computed(() => {
    const p = this.perfil();
    if (!p) return 0;
    return Math.floor((Date.now() - new Date(p.desde).getTime()) / (365.25 * 24 * 3600 * 1000));
  });

  protected readonly desdeTexto = computed(() => {
    const p = this.perfil();
    if (!p) return '';
    return new Date(p.desde).toLocaleDateString('pt-BR', { month: 'long', year: 'numeric' });
  });

  ngOnInit(): void {
    this.rota.paramMap.subscribe(() => this.carregar());
  }

  carregar(): void {
    const id = Number(this.rota.snapshot.paramMap.get('id'));
    if (!Number.isInteger(id) || id <= 0) { this.erro.set('nao-encontrado'); this.carregando.set(false); return; }
    this.carregando.set(true);
    this.erro.set(null);
    this.api.buscar(id).subscribe({
      next: (p) => {
        this.perfil.set(p);
        document.title = `${p.nome} · HABILI`;
        this.carregando.set(false);
        this.servicoApi.listar().subscribe({ next: (todos) => this.servicos.set(todos.filter((s) => s.prestador.id === p.id)), error: () => undefined });
      },
      error: (e: unknown) => {
        this.erro.set(e instanceof HttpErrorResponse && e.status === 404 ? 'nao-encontrado' : 'falha');
        this.carregando.set(false);
      },
    });
  }

  // Um serviço: vai direto ao pedido. Vários: mostra a aba de serviços.
  solicitar(): void {
    const lista = this.servicos();
    if (lista.length === 1) {
      this.router.navigate(['/servicos', lista[0].id], { queryParams: { solicitar: 1 } });
    } else {
      this.aba.set('servicos');
      setTimeout(() => document.getElementById('servicos-do-perfil')?.scrollIntoView({ behavior: 'smooth', block: 'start' }));
    }
  }
}
