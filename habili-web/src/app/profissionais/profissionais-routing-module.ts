import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { ListaProfissionais } from './lista/lista';
import { PerfilProfissional } from './perfil/perfil';

const routes: Routes = [
  { path: '', component: ListaProfissionais },
  { path: ':id', component: PerfilProfissional },
];

@NgModule({ imports: [RouterModule.forChild(routes)], exports: [RouterModule] })
export class ProfissionaisRoutingModule {}
