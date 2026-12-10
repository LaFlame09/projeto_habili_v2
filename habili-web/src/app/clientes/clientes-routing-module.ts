import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { Cadastro } from './cadastro/cadastro';

import { authGuard } from '../core/guards/auth-guard';
import { PerfilCliente } from './perfil/perfil';

// 'cadastro' vem antes de ':id' para não ser confundido com um perfil.
const routes: Routes = [
  { path: 'cadastro', component: Cadastro },
  { path: ':id', component: PerfilCliente, canActivate: [authGuard] },
];

@NgModule({
  imports: [RouterModule.forChild(routes)],
  exports: [RouterModule],
})
export class ClientesRoutingModule {}
