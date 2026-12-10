import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { Estrelas } from './estrelas';

describe('Estrelas', () => {
  function criar(nota: number | null, total: number | null = null) {
    TestBed.configureTestingModule({ declarations: [Estrelas] });
    const f = TestBed.createComponent(Estrelas);
    f.componentRef.setInput('nota', nota);
    f.componentRef.setInput('total', total);
    f.detectChanges();
    return f.nativeElement as HTMLElement;
  }

  it('mostra a nota com vírgula e o total', () => {
    const el = criar(4.5, 12);
    expect(el.textContent).toContain('4,5');
    expect(el.textContent).toContain('(12)');
    expect((el.querySelector('.frente') as HTMLElement).style.width).toBe('90%');
  });

  it('sem nota mostra "Novo na HABILI"', () => {
    expect(criar(null).textContent).toContain('Novo na HABILI');
  });
});
