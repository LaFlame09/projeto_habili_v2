import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { environment } from '../../../environments/environment';
import { Auth } from '../../core/services/auth';
import { LayoutModule } from '../layout-module';
import { Layout } from './layout';

describe('Layout', () => {
  let fixture: ComponentFixture<Layout>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [LayoutModule],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    fixture = TestBed.createComponent(Layout);
    await fixture.whenStable();
  });

  it('tem cabeçalho com busca, conteúdo e rodapé', () => {
    const tela = fixture.nativeElement as HTMLElement;
    expect(tela.querySelector('header nav')?.textContent).toContain('Profissionais');
    expect(tela.querySelector('router-outlet')).not.toBeNull();
    expect(tela.querySelector('footer')).not.toBeNull();
  });

  it('sem login, não mostra os links da conta', () => {
    const tela = fixture.nativeElement as HTMLElement;
    expect(tela.querySelector('aside.lateral')).toBeNull();
    expect(tela.textContent).toContain('Entrar');
  });
});

describe('Layout logado', () => {
  it('mostra o nome, "Minhas contratações", "Sair" e, para prestador, "Pedidos recebidos"', async () => {
    await TestBed.configureTestingModule({
      imports: [LayoutModule],
      providers: [
        provideRouter([{ path: 'dashboard', children: [] }]),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: Auth, useValue: { usuario: () => ({ id: 5, nome: 'Ana Souza', perfil: 'USUARIO' }), estaLogado: () => true, logout: () => undefined } },
      ],
    }).compileComponents();
    const fixture = TestBed.createComponent(Layout);
    const http = TestBed.inject(HttpTestingController);
    await TestBed.inject(Router).navigateByUrl('/dashboard');
    fixture.detectChanges();
    http.match(`${environment.apiUrl}/usuarios/5/prestador`).forEach((r) => r.flush({ id: 1 }));
    await fixture.whenStable();
    fixture.detectChanges();

    const conta = (fixture.nativeElement as HTMLElement).querySelector('aside.lateral')!;
    expect(conta.textContent).toContain('Minhas contratações');
    expect(conta.textContent).toContain('Pedidos recebidos');
    expect(conta.textContent).toContain('Sair');
  });

  it('no celular, o botão Menu abre a gaveta com os itens da conta e o Sair', async () => {
    await TestBed.configureTestingModule({
      imports: [LayoutModule],
      providers: [
        provideRouter([{ path: 'dashboard', children: [] }]),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: Auth, useValue: { usuario: () => ({ id: 5, nome: 'Ana Souza', perfil: 'USUARIO' }), estaLogado: () => true, logout: () => undefined } },
      ],
    }).compileComponents();
    const fixture = TestBed.createComponent(Layout);
    await TestBed.inject(Router).navigateByUrl('/dashboard');
    fixture.detectChanges();
    await fixture.whenStable();
    const tela = fixture.nativeElement as HTMLElement;
    expect(tela.querySelector('.gaveta')).toBeNull();
    tela.querySelector<HTMLButtonElement>('.aba-menu')!.click();
    fixture.detectChanges();
    const gaveta = tela.querySelector('.gaveta')!;
    expect(gaveta.textContent).toContain('Minhas contratações');
    expect(gaveta.textContent).toContain('Configurações');
    expect(gaveta.textContent).toContain('Sair');
    gaveta.querySelector<HTMLAnchorElement>('a')!.click();
    fixture.detectChanges();
    expect(tela.querySelector('.gaveta')).toBeNull();
  });
});
