import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { Contratacao, Papel } from '../../core/models/contratacao';
import { Notificacoes } from '../../core/services/notificacoes';
import { formatarData, hojeEmBrasilia } from '../../core/utils/periodo';
import { ListaPedidos } from '../lista-pedidos';

type Aba = 'pendentes' | 'andamento' | 'concluidos' | 'cancelados';

// "Pedidos recebidos" (prestador): GET /contratacoes?papel=prestador.
// Pendente: aceitar, recusar ou contrapropor. Aceita: concluir (a partir da data de início) ou cancelar.
@Component({
  selector: 'app-pedidos-recebidos',
  standalone: false,
  styleUrl: '../pedidos.scss',
  templateUrl: './pedidos-recebidos.html',
})
export class PedidosRecebidos extends ListaPedidos implements OnInit {
  private readonly notificacoes = inject(Notificacoes);
  protected readonly papel: Papel = 'prestador';

  protected readonly abas: { chave: Aba; nome: string }[] = [
    { chave: 'pendentes', nome: 'Pendentes' },
    { chave: 'andamento', nome: 'Em andamento' },
    { chave: 'concluidos', nome: 'Concluídos' },
    { chave: 'cancelados', nome: 'Cancelados' },
  ];
  protected readonly vazio: Record<Aba, string> = {
    pendentes: 'Nenhum pedido aguardando sua resposta.',
    andamento: 'Nenhum serviço em andamento.',
    concluidos: 'Você ainda não concluiu nenhum serviço.',
    cancelados: 'Nenhum pedido cancelado, recusado ou expirado.',
  };
  protected readonly aba = signal<Aba>('pendentes');

  // Pedidos que chegaram desde a última visita a esta tela (ficam em destaque no topo).
  private readonly novosIds = signal<Set<number>>(new Set());
  protected readonly novos = computed(() => this.pedidos().filter((p) => p.status === 'PENDENTE' && this.novosIds().has(p.id)));

  private grupoDe(p: Contratacao): Aba {
    switch (p.status) {
      case 'PENDENTE': case 'CONTRAPROPOSTA': return 'pendentes';
      case 'ACEITA': return 'andamento';
      case 'CONCLUIDA': return 'concluidos';
      default: return 'cancelados'; // CANCELADA, RECUSADA, EXPIRADA
    }
  }
  // Os novos aparecem só no destaque, para não repetir o mesmo cartão.
  protected readonly daAba = computed(() => this.pedidos().filter((p) => this.grupoDe(p) === this.aba() && !this.novos().includes(p)));
  protected readonly contagem = computed<Record<Aba, number>>(() => {
    const c: Record<Aba, number> = { pendentes: 0, andamento: 0, concluidos: 0, cancelados: 0 };
    this.pedidos().forEach((p) => c[this.grupoDe(p)]++);
    return c;
  });

  override ngOnInit(): void {
    super.ngOnInit();
    // Pega quais pedidos são novos e já marca como vistos (a bolinha do menu some).
    this.notificacoes.carregar().subscribe({
      next: (r) => {
        this.novosIds.set(new Set(r.pedidosNovosIds));
        this.notificacoes.marcarVistos().subscribe({ error: () => undefined });
      },
      error: () => undefined,
    });
  }
  protected readonly formatarData = formatarData;

  aceitar(pedido: Contratacao): void {
    this.executar(
      pedido.id,
      this.contratacaoApi.aceitar(pedido.id),
      'Pedido aceito! O telefone do cliente já aparece no pedido.',
    );
  }

  concluir(pedido: Contratacao): void {
    this.executar(pedido.id, this.contratacaoApi.concluir(pedido.id), 'Serviço concluído.');
  }

  // O back só deixa concluir a partir da data de início (horário de Brasília).
  podeConcluir(pedido: Contratacao): boolean {
    return hojeEmBrasilia() >= pedido.dataInicio;
  }

  contrapropostaEnviada(atualizado: Contratacao): void {
    this.atualizar(atualizado);
    this.fecharPainel();
  }
}
