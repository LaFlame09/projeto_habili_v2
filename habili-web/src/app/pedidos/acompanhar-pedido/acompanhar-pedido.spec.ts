import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { describe, expect, it } from 'vitest';
import { AcompanharPedido } from './acompanhar-pedido';

describe('AcompanharPedido', () => {
  it('só busca os dados quando o painel é aberto', () => {
    TestBed.configureTestingModule({
      declarations: [AcompanharPedido],
      imports: [FormsModule],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const http = TestBed.inject(HttpTestingController);
    const f = TestBed.createComponent(AcompanharPedido);
    f.componentRef.setInput('pedidoId', 7);
    f.componentRef.setInput('status', 'ACEITA');
    f.componentRef.setInput('papel', 'prestador');
    f.detectChanges();
    http.expectNone((r) => r.url.includes('/contratacoes/7'));

    (f.nativeElement as HTMLElement).querySelector('button')!.click();
    f.detectChanges();
    http.expectOne((r) => r.url.endsWith('/contratacoes/7/historico')).flush([]);
    http.expectOne((r) => r.url.endsWith('/contratacoes/7/andamento')).flush({ etapas: [], proximas: ['INICIADO'] });
    http.expectOne((r) => r.url.endsWith('/contratacoes/7/disputa')).flush({ podeAbrir: true, motivoBloqueio: null, atual: null });
    f.detectChanges();
    expect((f.nativeElement as HTMLElement).textContent).toContain('Serviço iniciado');
    expect((f.nativeElement as HTMLElement).textContent).toContain('Relatar um problema');
  });
});
