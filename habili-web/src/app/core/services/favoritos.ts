import { Service, signal } from '@angular/core';

const CHAVE = 'habili.favoritos';

// Serviços e profissionais salvos pelo usuário. Fica só neste navegador (localStorage).
@Service()
export class Favoritos {
  private readonly estado = signal<{ servicos: number[]; profissionais: number[] }>(ler());
  readonly servicos = () => this.estado().servicos;
  readonly profissionais = () => this.estado().profissionais;

  servicoFavorito(id: number): boolean { return this.estado().servicos.includes(id); }
  profissionalFavorito(id: number): boolean { return this.estado().profissionais.includes(id); }

  alternarServico(id: number): void {
    this.estado.update((e) => ({ ...e, servicos: alternar(e.servicos, id) }));
    this.salvar();
  }

  alternarProfissional(id: number): void {
    this.estado.update((e) => ({ ...e, profissionais: alternar(e.profissionais, id) }));
    this.salvar();
  }

  private salvar(): void {
    try { localStorage.setItem(CHAVE, JSON.stringify(this.estado())); } catch { /* sem localStorage: vale até recarregar */ }
  }
}

function alternar(lista: number[], id: number): number[] {
  return lista.includes(id) ? lista.filter((i) => i !== id) : [...lista, id];
}

function ler(): { servicos: number[]; profissionais: number[] } {
  try {
    const bruto = JSON.parse(localStorage.getItem(CHAVE) ?? 'null');
    return { servicos: Array.isArray(bruto?.servicos) ? bruto.servicos : [], profissionais: Array.isArray(bruto?.profissionais) ? bruto.profissionais : [] };
  } catch {
    return { servicos: [], profissionais: [] };
  }
}
