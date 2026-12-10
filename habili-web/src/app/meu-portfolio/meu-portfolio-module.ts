import { CommonModule } from '@angular/common';
import { NgModule } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { SharedModule } from '../shared/shared-module';
import { MeuPortfolio } from './meu-portfolio';

@NgModule({
  declarations: [MeuPortfolio],
  imports: [CommonModule, FormsModule, SharedModule, RouterModule.forChild([{ path: '', component: MeuPortfolio }])],
})
export class MeuPortfolioModule {}
