import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { Regras } from '../../models/simulacao';
import { SimulacaoService } from '../../services/simulacao.service';
import { Modelo } from './modelo';

const REGRAS: Regras = {
  faixas: [
    { faixa: 'FAIXA_1', numero: 1, rendaMaxima: 3200, taxaMinima: 4, taxaMaxima: 5, subsidioMaximo: 65000, valorMaximoImovel: 275000, bancos: ['CAIXA'] },
    { faixa: 'FAIXA_2', numero: 2, rendaMaxima: 5000, taxaMinima: 4.75, taxaMaxima: 7, subsidioMaximo: 65000, valorMaximoImovel: 275000, bancos: ['CAIXA'] },
    { faixa: 'FAIXA_3', numero: 3, rendaMaxima: 9600, taxaMinima: 7.66, taxaMaxima: 8.16, subsidioMaximo: 0, valorMaximoImovel: 400000, bancos: ['CAIXA', 'ITAU'] },
    { faixa: 'FAIXA_4', numero: 4, rendaMaxima: 13000, taxaMinima: 10, taxaMaxima: 10, subsidioMaximo: 0, valorMaximoImovel: 600000, bancos: ['CAIXA'] },
  ],
  faixaDoCliente: 'FAIXA_1',
  idadeMinima: 18,
  percentualMaximoFinanciado: 80,
  prazos: [
    {
      banco: 'CAIXA',
      descricao: 'Prazo de até 420 meses, com a idade do participante mais velho somada ao prazo até 80 anos e 6 meses (seguro habitacional).',
      prazoMaximoMeses: 420,
      exemplos: [
        { idade: 30, meses: 420 },
        { idade: 50, meses: 366 },
        { idade: 70, meses: 126 },
      ],
    },
    {
      banco: 'ITAU',
      descricao: 'Prazo de até 420 meses, com a idade do participante mais velho somada ao prazo até 80 anos e 6 meses (seguro habitacional).',
      prazoMaximoMeses: 420,
      exemplos: [
        { idade: 30, meses: 420 },
        { idade: 50, meses: 366 },
        { idade: 70, meses: 126 },
      ],
    },
  ],
};

describe('Modelo', () => {
  let component: Modelo;
  let fixture: ComponentFixture<Modelo>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Modelo],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    // Sem dados de identificação o componente redireciona para /simular.
    TestBed.inject(SimulacaoService).dados.set({
      nome: 'Maria',
      dataNascimento: '1996-12-05',
      dataContratacao: '2026-12-05',
      tipoRenda: 'PROPRIA',
      renda: 3000,
      valorImovel: 200000,
    });

    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(Modelo);
    component = fixture.componentInstance;
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('busca as regras com a renda do cliente e destaca a faixa dele', async () => {
    http.expectOne((req) => req.url === '/api/regras' && req.params.get('renda') === '3000').flush(REGRAS);
    await fixture.whenStable();
    const tela: HTMLElement = fixture.nativeElement;

    expect(tela.querySelectorAll('.tabela tbody tr').length).toBe(4);
    expect(tela.querySelector('.sua-faixa')?.textContent).toContain('Sua faixa');
    expect(tela.querySelector('.sua-faixa')?.textContent).toContain('1');
    expect(tela.textContent).toContain('Caixa ou Itaú');
    expect(tela.textContent).toContain('Nas faixas 1 e 2');
    expect(tela.querySelector('.prazos')?.textContent).toContain('80 anos e 6 meses');
    // Caixa e Itaú têm a mesma regra: aparecem juntos, com a tabela de exemplos.
    expect(tela.querySelectorAll('.prazos h3').length).toBe(1);
    expect(tela.querySelector('.prazos h3')?.textContent).toContain('Caixa e Itaú');
    expect(tela.querySelector('.prazos')?.textContent).toContain('366 meses');
    expect(tela.querySelector('.botao')?.textContent).toContain('Ver minha simulação');
  });
});
