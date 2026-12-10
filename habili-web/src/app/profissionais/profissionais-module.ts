import { FormsModule } from '@angular/forms';
import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { SharedModule } from '../shared/shared-module';
import { ListaProfissionais } from './lista/lista';
import { PerfilProfissional } from './perfil/perfil';
import { ProfissionaisRoutingModule } from './profissionais-routing-module';

@NgModule({
  declarations: [ListaProfissionais, PerfilProfissional],
  imports: [CommonModule, FormsModule, SharedModule, ProfissionaisRoutingModule],
})
export class ProfissionaisModule {}
