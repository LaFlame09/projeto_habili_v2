import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { CartaoServico } from './cartao-servico/cartao-servico';
import { Lightbox } from './lightbox/lightbox';
import { Avatar } from './avatar/avatar';
import { Estrelas } from './estrelas/estrelas';
import { Logo } from './logo/logo';
import { IniciaisPipe } from './pipes/iniciais-pipe';

@NgModule({
  declarations: [Logo, IniciaisPipe, CartaoServico, Estrelas, Avatar, Lightbox],
  imports: [CommonModule, RouterModule],
  exports: [Logo, IniciaisPipe, CartaoServico, Estrelas, Avatar, Lightbox],
})
export class SharedModule {}
