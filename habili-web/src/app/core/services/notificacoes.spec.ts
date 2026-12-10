import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Notificacoes, ResumoNotificacoes } from './notificacoes';

const resumo = (p: Partial<ResumoNotificacoes>): ResumoNotificacoes => ({ pedidosNovos: 0, pedidosNovosIds: [], pedidosPendentes: 0, mensagensNaoLidas: 0, ...p });

describe('Notificacoes (central de avisos)', () => {
  let n: Notificacoes;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    n = TestBed.inject(Notificacoes);
    n.iniciarHistorico(5);
  });

  it('nova solicitação vira aviso lateral e entra no histórico do sininho', () => {
    n.anunciar(resumo({ pedidosNovos: 2 }), true);
    expect(n.toasts().length).toBe(1);
    expect(n.avisos()[0].texto).toContain('2 novas solicitações');
    expect(n.naoLidos()).toBe(1);
  });

  it('não repete o aviso enquanto o número não aumenta, e não avisa quem não é prestador', () => {
    n.anunciar(resumo({ pedidosNovos: 1 }), true);
    n.anunciar(resumo({ pedidosNovos: 1 }), true);
    expect(n.avisos().length).toBe(1);
    n.anunciar(resumo({ pedidosNovos: 3 }), false);
    expect(n.avisos().length).toBe(1);
  });

  it('mensagem não lida gera aviso que abre o chat (sem link)', () => {
    n.anunciar(resumo({ mensagensNaoLidas: 1 }), false);
    expect(n.avisos()[0].tipo).toBe('mensagem');
    expect(n.avisos()[0].link).toBeNull();
  });

  it('marcar como lida zera o contador; o histórico volta ao recarregar o mesmo usuário', () => {
    n.anunciar(resumo({ pedidosNovos: 1 }), true);
    n.marcarTodasLidas();
    expect(n.naoLidos()).toBe(0);
    n.avisos.set([]);
    n.iniciarHistorico(5);
    expect(n.avisos().length).toBe(1);
    n.iniciarHistorico(6);
    expect(n.avisos().length).toBe(0);
  });

  it('guarda no máximo 30 avisos e o aviso lateral some ao dispensar', () => {
    for (let i = 1; i <= 35; i++) n.anunciar(resumo({ pedidosNovos: i }), true);
    expect(n.avisos().length).toBe(30);
    n.dispensar(n.toasts()[0].id);
    expect(n.toasts().length).toBe(2);
  });
});
