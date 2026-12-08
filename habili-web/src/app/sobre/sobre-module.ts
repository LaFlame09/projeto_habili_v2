import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { Sobre } from './sobre';

@NgModule({
  declarations: [Sobre],
  imports: [CommonModule, RouterModule.forChild([{ path: '', component: Sobre }])],
})
export class SobreModule {}
