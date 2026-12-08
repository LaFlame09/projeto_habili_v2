import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { DetalheServico } from './detalhe/detalhe';
import { Explorar } from './explorar/explorar';

const routes: Routes = [
  { path: ':id', component: DetalheServico },
  { path: '', pathMatch: 'full', component: Explorar },
];

@NgModule({
  imports: [RouterModule.forChild(routes)],
  exports: [RouterModule],
})
export class ServicosRoutingModule {}
