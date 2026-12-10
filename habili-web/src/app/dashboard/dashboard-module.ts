import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { SharedModule } from '../shared/shared-module';
import { MeuProgresso } from './meu-progresso/meu-progresso';
import { Dashboard } from './dashboard/dashboard';
import { DashboardRoutingModule } from './dashboard-routing-module';

@NgModule({ declarations: [Dashboard, MeuProgresso], imports: [CommonModule, SharedModule, DashboardRoutingModule] })
export class DashboardModule {}
