import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatButtonModule } from '@angular/material/button';
import { MatDividerModule } from '@angular/material/divider';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';

import { SharedModule } from '../shared/shared-module';
import { LayoutRoutingModule } from './layout-routing-module';
import { FormsModule } from '@angular/forms';
import { Layout } from './layout/layout';
import { ChatDock } from './chat-dock/chat-dock';
import { Sino } from './sino/sino';
import { Avisos } from './avisos/avisos';

@NgModule({
  declarations: [Layout, ChatDock, Sino, Avisos],
  imports: [
    CommonModule,
    FormsModule,
    MatIconModule,
    MatButtonModule,
    MatMenuModule,
    MatDividerModule,
    SharedModule,
    LayoutRoutingModule,
  ],
})
export class LayoutModule {}
