import { provideHttpClient } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormGroup } from '@angular/forms';
import { provideRouter } from '@angular/router';

import { SimulacaoService } from '../../services/simulacao.service';
import { Identificacao } from './identificacao';

describe('Identificacao', () => {
  let fixture: ComponentFixture<Identificacao>;
  let component: Identificacao;

  // O formulário é protegido no componente; o teste acessa direto.
  const form = () => (component as unknown as { form: FormGroup }).form;

  const preencher = (valores: Record<string, unknown>) =>
    form().patchValue({
      nome: 'Maria',
      tipoRenda: 'PROPRIA',
      renda: 7000,
      valorImovel: 300000,
      dataContratacao: '2026-12-05',
      ...valores,
    });

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Identificacao],
      providers: [provideRouter([{ path: '**', children: [] }]), provideHttpClient()],
    }).compileComponents();
    fixture = TestBed.createComponent(Identificacao);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('aceita quem faz 18 anos exatamente na data da contratação', () => {
    preencher({ dataNascimento: '2008-12-05' });
    expect(form().hasError('titularMenor')).toBe(false);
  });

  it('recusa quem ainda não tem 18 anos na data da contratação', () => {
    preencher({ dataNascimento: '2008-12-06' });
    expect(form().hasError('titularMenor')).toBe(true);
  });

  it('recusa outro participante com menos de 18 anos', () => {
    preencher({ dataNascimento: '1990-01-01', tipoRenda: 'FAMILIAR', dataNascimentoParticipante: '2010-01-01' });
    expect(form().hasError('participanteMenor')).toBe(true);
  });

  it('só mostra o outro participante com renda familiar', async () => {
    const tela: HTMLElement = fixture.nativeElement;
    expect(tela.querySelector('[formControlName="dataNascimentoParticipante"]')).toBeNull();
    form().get('tipoRenda')!.setValue('FAMILIAR');
    await fixture.whenStable();
    expect(tela.querySelector('[formControlName="dataNascimentoParticipante"]')).not.toBeNull();
  });

  it('com renda própria não envia o outro participante', () => {
    preencher({ dataNascimento: '1990-01-01', tipoRenda: 'FAMILIAR', dataNascimentoParticipante: '1960-01-01' });
    form().get('tipoRenda')!.setValue('PROPRIA');
    (component as unknown as { enviar: () => void }).enviar();
    const dados = TestBed.inject(SimulacaoService).dados();
    expect(dados?.dataNascimento).toBe('1990-01-01');
    expect(dados?.dataNascimentoParticipante).toBeNull();
    expect(dados?.dataContratacao).toBe('2026-12-05');
  });
});
