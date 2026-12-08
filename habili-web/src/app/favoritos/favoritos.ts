import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { Profissional } from '../core/models/profissional';
import { Servico } from '../core/models/servico';
import { Favoritos } from '../core/services/favoritos';
import { ProfissionalApi } from '../core/services/profissional-api';
import { ServicoApi } from '../core/services/servico-api';

// Serviços e profissionais salvos (ficam neste navegador).
@Component({ selector: 'app-favoritos', standalone: false, styleUrl: './favoritos.scss', templateUrl: './favoritos.html' })
export class FavoritosPagina implements OnInit {
  protected readonly favoritos = inject(Favoritos);
  private readonly servicoApi = inject(ServicoApi);
  private readonly profissionalApi = inject(ProfissionalApi);
  protected readonly servicos = signal<Servico[]>([]);
  protected readonly profissionais = signal<Profissional[]>([]);
  protected readonly carregando = signal(true);

  protected readonly servicosSalvos = computed(() => this.servicos().filter((s) => this.favoritos.servicos().includes(s.id)));
  protected readonly profissionaisSalvos = computed(() => this.profissionais().filter((p) => this.favoritos.profissionais().includes(p.id)));

  ngOnInit(): void {
    document.title = 'Favoritos · HABILI';
    let pendentes = 2;
    const fim = () => { if (--pendentes === 0) this.carregando.set(false); };
    this.servicoApi.listar().subscribe({ next: (s) => { this.servicos.set(s); fim(); }, error: fim });
    this.profissionalApi.listar().subscribe({ next: (p) => { this.profissionais.set(p); fim(); }, error: fim });
  }
}
