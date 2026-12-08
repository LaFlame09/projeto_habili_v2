import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { Profissional } from '../../core/models/profissional';
import { SUFIXO_COBRANCA } from '../../core/models/servico';
import { Favoritos } from '../../core/services/favoritos';
import { ProfissionalApi } from '../../core/services/profissional-api';

function simples(t: string): string {
  return t.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();
}

// "Profissionais": lista pública (GET /prestadores) com busca e filtros.
@Component({
  selector: 'app-lista-profissionais',
  standalone: false,
  styleUrl: './lista.scss',
  templateUrl: './lista.html',
})
export class ListaProfissionais implements OnInit {
  private readonly api = inject(ProfissionalApi);
  protected readonly favoritos = inject(Favoritos);
  protected readonly sufixo = SUFIXO_COBRANCA;

  protected readonly profissionais = signal<Profissional[]>([]);
  protected readonly carregando = signal(true);
  protected readonly erro = signal(false);
  protected readonly filtrosAbertos = signal(false);

  protected readonly busca = signal('');
  protected readonly cidade = signal('');
  protected readonly preco = signal('');
  protected readonly soVerificados = signal(false);
  protected readonly soAgendaAberta = signal(false);

  // Filtros "em edição" só valem ao clicar em "Aplicar filtros".
  private readonly aplicados = signal({ cidade: '', preco: '', verificados: false, agenda: false });

  protected readonly cidades = computed(() =>
    [...new Set(this.profissionais().map((p) => p.cidade).filter((c): c is string => !!c))].sort((a, b) => a.localeCompare(b, 'pt-BR')),
  );

  protected readonly filtrados = computed(() => {
    const termo = simples(this.busca().trim());
    const f = this.aplicados();
    return this.profissionais().filter((p) => {
      if (f.cidade && p.cidade !== f.cidade) return false;
      if (f.verificados && !p.verificado) return false;
      if (f.agenda && p.agendaCheia) return false;
      if (f.preco) {
        const max = Number(f.preco);
        if (p.menorPreco == null || p.menorPreco > max) return false;
      }
      if (!termo) return true;
      return simples(`${p.nome} ${p.categorias.join(' ')} ${p.biografia ?? ''} ${p.cidade ?? ''}`).includes(termo);
    });
  });

  ngOnInit(): void {
    document.title = 'Profissionais · HABILI';
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.erro.set(false);
    this.api.listar().subscribe({
      next: (lista) => { this.profissionais.set(lista); this.carregando.set(false); },
      error: () => { this.erro.set(true); this.carregando.set(false); },
    });
  }

  aplicar(): void {
    this.aplicados.set({ cidade: this.cidade(), preco: this.preco(), verificados: this.soVerificados(), agenda: this.soAgendaAberta() });
    this.filtrosAbertos.set(false);
  }

  limpar(): void {
    this.busca.set(''); this.cidade.set(''); this.preco.set(''); this.soVerificados.set(false); this.soAgendaAberta.set(false);
    this.aplicar();
  }

  alternar(evento: Event, id: number): void {
    evento.preventDefault();
    evento.stopPropagation();
    this.favoritos.alternarProfissional(id);
  }
}
