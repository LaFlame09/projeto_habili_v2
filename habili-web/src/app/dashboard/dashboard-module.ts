import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { SharedModule } from '../shared/shared-module';
import { Dashboard } from './dashboard/dashboard';
import { DashboardRoutingModule } from './dashboard-routing-module';

@NgModule({ declarations: [Dashboard], imports: [CommonModule, SharedModule, DashboardRoutingModule] })
export class DashboardModule {}
