import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { CartaoServico } from './cartao-servico/cartao-servico';
import { Logo } from './logo/logo';
import { IniciaisPipe } from './pipes/iniciais-pipe';

@NgModule({
  declarations: [Logo, IniciaisPipe, CartaoServico],
  imports: [CommonModule, RouterModule],
  exports: [Logo, IniciaisPipe, CartaoServico],
})
export class SharedModule {}
