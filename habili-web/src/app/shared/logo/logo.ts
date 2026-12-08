import { Component, input } from '@angular/core';

// Logo HABILI: palavra em Montserrat ExtraBold com o "A" desenhado (triângulo verde-limão).
// tom: "claro" (texto branco, para fundo escuro) ou "escuro" (texto azul-marinho, fundo claro).
@Component({
  selector: 'app-logo',
  standalone: false,
  styleUrl: './logo.scss',
  templateUrl: './logo.html',
})
export class Logo {
  readonly tom = input<'claro' | 'escuro'>('claro');
  readonly tamanho = input<'pequeno' | 'normal' | 'grande' | 'enorme'>('normal');
}
