import { Component, inject, input } from '@angular/core';
import { Servico, SUFIXO_COBRANCA } from '../../core/models/servico';
import { Favoritos } from '../../core/services/favoritos';
import { urlArquivo } from '../../core/utils/arquivo';
import { IMAGEM_PADRAO, imagemDaCategoria } from '../../core/utils/imagens-servicos';

// Cartão de serviço (foto, título, local, preço) com coração de favoritos.
@Component({
  selector: 'app-cartao-servico',
  standalone: false,
  styleUrl: './cartao-servico.scss',
  templateUrl: './cartao-servico.html',
})
export class CartaoServico {
  protected readonly favoritos = inject(Favoritos);
  readonly servico = input.required<Servico>();
  protected readonly sufixo = SUFIXO_COBRANCA;

  protected imagem(): string {
    return urlArquivo(this.servico().imagemUrl) ?? imagemDaCategoria(this.servico().categoria.nome);
  }

  protected imagemErro(evento: Event): void {
    const img = evento.target as HTMLImageElement;
    img.onerror = null;
    img.src = IMAGEM_PADRAO;
  }

  protected alternar(evento: Event): void {
    evento.preventDefault();
    evento.stopPropagation();
    this.favoritos.alternarServico(this.servico().id);
  }
}
