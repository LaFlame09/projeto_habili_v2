import { CommonModule } from '@angular/common';
import { NgModule } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { GestaoDisputas } from './gestao-disputas';

@NgModule({
  declarations: [GestaoDisputas],
  imports: [CommonModule, FormsModule, RouterModule.forChild([{ path: '', component: GestaoDisputas }])],
})
export class GestaoDisputasModule {}
