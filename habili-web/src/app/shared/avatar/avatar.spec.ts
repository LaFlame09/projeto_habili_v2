import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { Avatar } from './avatar';

describe('Avatar', () => {
  function criar(nome: string, fotoUrl: string | null) {
    TestBed.configureTestingModule({ declarations: [Avatar] });
    const f = TestBed.createComponent(Avatar);
    f.componentRef.setInput('nome', nome);
    f.componentRef.setInput('fotoUrl', fotoUrl);
    f.detectChanges();
    return f.nativeElement as HTMLElement;
  }

  it('sem foto mostra as iniciais', () => {
    const el = criar('Miguel Santos', null);
    expect(el.querySelector('img')).toBeNull();
    expect(el.textContent?.trim()).toBe('MS');
  });

  it('com foto mostra a imagem apontando para a API', () => {
    const el = criar('Ana', '/arquivos/abc.jpg');
    expect(el.querySelector('img')?.getAttribute('src')).toContain('/arquivos/abc.jpg');
  });

  it('se a imagem falhar volta para as iniciais', () => {
    TestBed.configureTestingModule({ declarations: [Avatar] });
    const f = TestBed.createComponent(Avatar);
    f.componentRef.setInput('nome', 'Ana Lima');
    f.componentRef.setInput('fotoUrl', '/arquivos/abc.jpg');
    f.detectChanges();
    const el = f.nativeElement as HTMLElement;
    el.querySelector('img')!.dispatchEvent(new Event('error'));
    f.detectChanges();
    expect(el.querySelector('img')).toBeNull();
    expect(el.textContent?.trim()).toBe('AL');
  });
});
