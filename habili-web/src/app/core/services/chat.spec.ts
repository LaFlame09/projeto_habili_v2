import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { environment } from '../../../environments/environment';
import { Auth } from './auth';
import { Chat } from './chat';
import { Notificacoes } from './notificacoes';

describe('Chat', () => {
  let chat: Chat;
  let http: HttpTestingController;
  const url = `${environment.apiUrl}/conversas`;
  const outro = { id: 7, nome: 'Ana M.', fotoUrl: null, cidade: null, uf: null, prestador: false };
  const conversa = { id: 3, outro, ultima: null, naoLidas: 0, atualizadaEm: '2026-12-09T10:00:00' };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([]),
        { provide: Auth, useValue: { usuario: () => ({ id: 1, nome: 'Eu' }) } }],
    });
    chat = TestBed.inject(Chat);
    http = TestBed.inject(HttpTestingController);
  });

  it('abre a conversa com a pessoa e deixa o serviço marcado', () => {
    chat.conversarCom(7, { id: 9, titulo: 'Pintura', preco: 100, tipoCobranca: 'POR_DIA', prestador: 'Ana M.' });
    http.expectOne({ method: 'POST', url }).flush(conversa);
    http.expectOne(`${url}/3/mensagens`).flush([]);
    http.match(() => true).forEach((r) => r.flush(null));
    expect(chat.aberto()).toBe(true);
    expect(chat.ativa()?.id).toBe(3);
    expect(chat.servicoMarcado()?.id).toBe(9);
  });

  it('envia a mensagem com o serviço marcado e limpa a marcação', () => {
    chat.ativa.set(conversa);
    chat.servicoMarcado.set({ id: 9, titulo: 'Pintura', preco: 100, tipoCobranca: 'POR_DIA', prestador: 'Ana M.' });
    chat.enviar('  Olá!  ');
    const req = http.expectOne({ method: 'POST', url: `${url}/3/mensagens` });
    expect(req.request.body).toEqual({ texto: 'Olá!', servicoId: 9 });
    req.flush({ id: 11, autorId: 1, texto: 'Olá!', servico: null, criadoEm: '2026-12-09T10:01:00' });
    expect(chat.mensagens().length).toBe(1);
    expect(chat.servicoMarcado()).toBeNull();
  });

  it('mostra a bolinha com o total de não lidas do resumo', () => {
    TestBed.inject(Notificacoes).resumo.set({ pedidosNovos: 0, pedidosNovosIds: [], pedidosPendentes: 0, mensagensNaoLidas: 4 });
    expect(chat.naoLidas()).toBe(4);
  });
});
