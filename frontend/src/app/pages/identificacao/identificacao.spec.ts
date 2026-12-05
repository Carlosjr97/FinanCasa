import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormGroup } from '@angular/forms';
import { provideRouter } from '@angular/router';

import { SimulacaoService } from '../../services/simulacao.service';
import { Identificacao } from './identificacao';

describe('Identificacao', () => {
  let fixture: ComponentFixture<Identificacao>;
  let component: Identificacao;
  let http: HttpTestingController;

  // O formulário e o envio são protegidos no componente; o teste acessa direto.
  const form = () => (component as unknown as { form: FormGroup }).form;
  const enviar = () => (component as unknown as { enviar: () => void }).enviar();

  const preencher = (valores: Record<string, unknown>) =>
    form().patchValue({
      nome: 'Maria',
      dataNascimento: '1990-01-01',
      tipoRenda: 'PROPRIA',
      renda: 7000,
      valorImovel: 300000,
      dataContratacao: '2026-12-05',
      ...valores,
    });

  const erroDoBackend = (corpo: object) =>
    http.expectOne('/api/simulacoes/validar').flush(corpo, { status: 400, statusText: 'Bad Request' });

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Identificacao],
      providers: [provideRouter([{ path: '**', children: [] }]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    fixture = TestBed.createComponent(Identificacao);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    await fixture.whenStable();
  });

  afterEach(() => http.verify());

  it('aceita quem faz 18 anos exatamente na data da contratação', () => {
    preencher({ dataNascimento: '2008-12-05' });
    expect(form().hasError('titularMenor')).toBe(false);
  });

  it('recusa quem ainda não tem 18 anos na data da contratação', () => {
    preencher({ dataNascimento: '2008-12-06' });
    expect(form().hasError('titularMenor')).toBe(true);
  });

  it('recusa outro participante com menos de 18 anos', () => {
    preencher({ tipoRenda: 'FAMILIAR', dataNascimentoParticipante: '2010-01-01' });
    expect(form().hasError('participanteMenor')).toBe(true);
  });

  it('só mostra o outro participante com renda familiar', async () => {
    const tela: HTMLElement = fixture.nativeElement;
    expect(tela.querySelector('[formControlName="dataNascimentoParticipante"]')).toBeNull();
    form().get('tipoRenda')!.setValue('FAMILIAR');
    await fixture.whenStable();
    expect(tela.querySelector('[formControlName="dataNascimentoParticipante"]')).not.toBeNull();
  });

  it('confere as regras no backend e só então guarda os dados', () => {
    preencher({ tipoRenda: 'FAMILIAR', dataNascimentoParticipante: '1960-01-01' });
    form().get('tipoRenda')!.setValue('PROPRIA');
    enviar();

    const req = http.expectOne('/api/simulacoes/validar');
    // Com renda própria não envia o outro participante.
    expect(req.request.body.dataNascimentoParticipante).toBeNull();
    expect(TestBed.inject(SimulacaoService).dados()).toBeNull();
    req.flush(null, { status: 204, statusText: 'No Content' });

    const dados = TestBed.inject(SimulacaoService).dados();
    expect(dados?.dataNascimento).toBe('1990-01-01');
    expect(dados?.dataContratacao).toBe('2026-12-05');
  });

  // O caso relatado: renda de R$ 5 mil (faixa 2) e imóvel de R$ 300 mil.
  it('mostra o erro de regra embaixo do campo que o backend apontou', async () => {
    preencher({ renda: 5000, valorImovel: 300000 });
    enviar();
    erroDoBackend({ mensagem: 'Com renda de até R$ 5.000,00 (faixa 2), o imóvel pode custar até R$ 275.000,00', campo: 'valorImovel' });
    await fixture.whenStable();

    expect(form().get('valorImovel')!.getError('servidor')).toBe('Com renda de até R$ 5.000,00 (faixa 2), o imóvel pode custar até R$ 275.000,00');
    expect(fixture.nativeElement.textContent).toContain('Com renda de até R$ 5.000,00 (faixa 2), o imóvel pode custar até R$ 275.000,00');
    expect(fixture.nativeElement.textContent).not.toContain('Informe o valor do imóvel');
    expect(TestBed.inject(SimulacaoService).dados()).toBeNull();

    // Corrigindo o valor, o erro some.
    form().get('valorImovel')!.setValue(275000);
    expect(form().get('valorImovel')!.hasError('servidor')).toBe(false);
  });

  it('mostra o erro geral quando o backend não aponta um campo', async () => {
    preencher({});
    enviar();
    erroDoBackend({ mensagem: 'Dados da simulação inválidos' });
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('.erro')?.textContent).toContain('Dados da simulação inválidos');
  });
});
