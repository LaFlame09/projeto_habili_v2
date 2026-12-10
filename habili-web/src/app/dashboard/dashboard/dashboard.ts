import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { Contratacao, NOME_STATUS, StatusContratacao } from '../../core/models/contratacao';
import { IndicadoresDashboard } from '../../core/models/dashboard';
import { Auth } from '../../core/services/auth';
import { ContratacaoApi } from '../../core/services/contratacao-api';
import { DashboardApi } from '../../core/services/dashboard-api';
import { Prestador } from '../../core/services/prestador';
import { descreverPeriodo } from '../../core/utils/periodo';

const ATIVAS: StatusContratacao[] = ['PENDENTE', 'CONTRAPROPOSTA', 'ACEITA'];

// Painel do usuário. Prestador: serviços realizados, pedidos pendentes, ganhos e próximos serviços.
// Cliente: contratações ativas e concluídas. ADMIN ainda vê os indicadores da plataforma.
@Component({
  selector: 'app-dashboard',
  standalone: false,
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
})
export class Dashboard implements OnInit {
  private readonly contratacaoApi = inject(ContratacaoApi);
  private readonly dashboardApi = inject(DashboardApi);
  protected readonly auth = inject(Auth);
  protected readonly prestador = inject(Prestador);
  protected readonly nomeStatus = NOME_STATUS;

  protected readonly comoCliente = signal<Contratacao[]>([]);
  protected readonly comoPrestador = signal<Contratacao[]>([]);
  protected readonly indicadores = signal<IndicadoresDashboard | null>(null);
  protected readonly aba = signal<'geral' | 'progresso'>('geral');
  protected readonly papelProgresso = signal<'prestador' | 'cliente'>('prestador');
  protected readonly carregando = signal(true);
  protected readonly erro = signal(false);

  protected readonly primeiroNome = computed(() => (this.auth.usuario()?.nome ?? '').split(' ')[0]);
  protected readonly admin = computed(() => this.auth.usuario()?.perfil === 'ADMIN');

  // ---- cliente ----
  protected readonly clienteAtivas = computed(() => this.comoCliente().filter((c) => ATIVAS.includes(c.status)).length);
  protected readonly clienteConcluidas = computed(() => this.comoCliente().filter((c) => c.status === 'CONCLUIDA').length);
  protected readonly clienteGasto = computed(() => soma(this.comoCliente().filter((c) => c.status === 'CONCLUIDA')));
  protected readonly recentes = computed(() => this.comoCliente().slice(0, 4));

  // ---- prestador ----
  protected readonly realizados = computed(() => this.comoPrestador().filter((c) => c.status === 'CONCLUIDA').length);
  protected readonly pendentes = computed(() => this.comoPrestador().filter((c) => c.status === 'PENDENTE' || c.status === 'CONTRAPROPOSTA').length);
  protected readonly ganhos = computed(() => soma(this.comoPrestador().filter((c) => c.status === 'CONCLUIDA')));
  protected readonly proximos = computed(() =>
    this.comoPrestador().filter((c) => c.status === 'ACEITA').sort((a, b) => a.dataInicio.localeCompare(b.dataInicio)).slice(0, 4),
  );

  ngOnInit(): void {
    document.title = 'Meu painel · HABILI';
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.erro.set(false);
    this.contratacaoApi.listar('cliente').subscribe({
      next: (lista) => { this.comoCliente.set(lista); this.depoisDoCliente(); },
      error: () => { this.erro.set(true); this.carregando.set(false); },
    });
    if (this.admin()) {
      this.dashboardApi.consultar().subscribe({ next: (d) => this.indicadores.set(d), error: () => undefined });
    }
  }

  periodo(c: Contratacao): string { return descreverPeriodo(c); }

  // Só pergunta pelos pedidos recebidos se for prestador.
  private depoisDoCliente(): void {
    this.prestador.verificar().subscribe({
      next: (eh) => {
        if (!eh) { this.carregando.set(false); return; }
        this.contratacaoApi.listar('prestador').subscribe({
          next: (lista) => { this.comoPrestador.set(lista); this.carregando.set(false); },
          error: () => { this.erro.set(true); this.carregando.set(false); },
        });
      },
      error: () => this.carregando.set(false),
    });
  }
}

function soma(lista: Contratacao[]): number {
  return lista.reduce((total, c) => total + Number(c.precoCombinado ?? 0), 0);
}
