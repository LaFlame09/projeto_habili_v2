import { Component, computed, inject, input, OnInit, signal } from '@angular/core';
import { NivelProfissionalDetalhe } from '../../core/models/avaliacao';
import { AvaliacaoApi } from '../../core/services/avaliacao-api';
import { Auth } from '../../core/services/auth';
import { ClienteApi } from '../../core/services/cliente-api';
import { Prestador } from '../../core/services/prestador';

// Cores e frases de cada nível (a ordem é a mesma da escada vinda do back).
const TEMAS: Record<number, { cor: string; brilho: string; frase: string }> = {
  1: { cor: '#7C8BA8', brilho: 'rgba(124,139,168,.35)', frase: 'Todo grande profissional começou aqui.' },
  2: { cor: '#C98A4B', brilho: 'rgba(201,138,75,.4)', frase: 'Você já tem seus primeiros clientes satisfeitos.' },
  3: { cor: '#A9B4C8', brilho: 'rgba(169,180,200,.45)', frase: 'Sua reputação já fala por você.' },
  4: { cor: '#F5B301', brilho: 'rgba(245,179,1,.45)', frase: 'Um dos profissionais mais confiáveis da região.' },
  5: { cor: '#B9F36B', brilho: 'rgba(185,243,107,.5)', frase: 'O topo da HABILI. Referência no que faz.' },
};

// Aba "Meu Progresso" do painel do prestador: nível atual, caminho até o Elite e o que falta para subir.
@Component({
  selector: 'app-meu-progresso',
  standalone: false,
  templateUrl: './meu-progresso.html',
  styleUrl: './meu-progresso.scss',
})
export class MeuProgresso implements OnInit {
  private readonly prestador = inject(Prestador);
  private readonly api = inject(AvaliacaoApi);
  private readonly clienteApi = inject(ClienteApi);
  private readonly auth = inject(Auth);

  // 'prestador': progresso como profissional; 'cliente': progresso como cliente (avaliações dos prestadores)
  readonly papel = input<'prestador' | 'cliente'>('prestador');

  protected readonly detalhe = signal<NivelProfissionalDetalhe | null>(null);
  protected readonly erro = signal(false);

  // média do avanço de cada requisito do próximo nível (0 a 100); no topo é 100
  protected readonly progresso = computed(() => {
    const d = this.detalhe();
    if (!d) return 0;
    if (!d.proximo || !d.requisitos.length) return 100;
    const soma = d.requisitos.reduce((t, r) => t + this.percentual(r.atual, r.necessario), 0);
    return Math.round(soma / d.requisitos.length);
  });

  protected readonly circunferencia = 2 * Math.PI * 54;
  protected readonly tema = (numero: number) => TEMAS[numero] ?? TEMAS[1];

  ngOnInit(): void { this.carregar(); }

  protected carregar(): void {
    this.erro.set(false);
    if (this.papel() === 'cliente') {
      const id = this.auth.usuario()?.id;
      if (!id) { this.erro.set(true); return; }
      this.clienteApi.nivel(id).subscribe({ next: (d) => this.detalhe.set(d), error: () => this.erro.set(true) });
      return;
    }
    this.prestador.perfilId().subscribe({
      next: (id) => this.api.nivel(id).subscribe({ next: (d) => this.detalhe.set(d), error: () => this.erro.set(true) }),
      error: () => this.erro.set(true),
    });
  }

  protected percentual(atual: number, necessario: number): number {
    return necessario > 0 ? Math.min(100, Math.round((atual / necessario) * 100)) : 100;
  }

  // 'feito' (já passou), 'atual' ou 'futuro'
  protected situacao(numero: number): 'feito' | 'atual' | 'futuro' {
    const atual = this.detalhe()?.atual.numero ?? 1;
    return numero < atual ? 'feito' : numero === atual ? 'atual' : 'futuro';
  }

  // quanto da linha entre o degrau i e o i+1 está preenchida
  protected trecho(indice: number): number {
    const d = this.detalhe();
    if (!d) return 0;
    const numero = indice + 1; // número do degrau de onde o trecho sai
    if (numero < d.atual.numero) return 100;
    if (numero === d.atual.numero) return d.proximo ? this.progresso() : 0;
    return 0;
  }

  protected formatar(nome: string, valor: number): string {
    return nome === 'Nota média' ? valor.toFixed(1).replace('.', ',') : String(valor);
  }
}
