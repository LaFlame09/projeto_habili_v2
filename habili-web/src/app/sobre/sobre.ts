import { Component, OnInit } from '@angular/core';

@Component({ selector: 'app-sobre', standalone: false, styleUrl: './sobre.scss', templateUrl: './sobre.html' })
export class Sobre implements OnInit {
  ngOnInit(): void { document.title = 'Sobre · HABILI'; }
}
