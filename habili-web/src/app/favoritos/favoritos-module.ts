import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { SharedModule } from '../shared/shared-module';
import { FavoritosPagina } from './favoritos';

@NgModule({
  declarations: [FavoritosPagina],
  imports: [CommonModule, SharedModule, RouterModule.forChild([{ path: '', component: FavoritosPagina }])],
})
export class FavoritosModule {}
