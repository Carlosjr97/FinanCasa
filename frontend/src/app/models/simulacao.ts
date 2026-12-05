export type TipoRenda = 'PROPRIA' | 'FAMILIAR';
export type Sistema = 'price' | 'sac';
export type Faixa = 'FAIXA_1' | 'FAIXA_2' | 'FAIXA_3' | 'FAIXA_4';
// A Caixa atende todas as faixas; o Itaú, só a faixa 3.
export type Banco = 'CAIXA' | 'ITAU';

// O que o usuário preenche na tela de identificação e vai para o backend.
// As datas vão no formato AAAA-MM-DD.
export interface SimulacaoRequest {
  nome: string;
  dataNascimento: string;
  // Outro participante do financiamento (renda familiar), opcional.
  dataNascimentoParticipante?: string | null;
  tipoRenda: TipoRenda;
  renda: number;
  valorImovel: number;
  // Data prevista da contratação: a idade é calculada nela.
  dataContratacao: string;
  // Sem banco, o backend simula pela Caixa.
  banco?: Banco;
}

// Idade em anos e meses completos.
export interface Idade {
  anos: number;
  meses: number;
}

export interface Parcela {
  numero: number;
  valor: number;
  juros: number;
  amortizacao: number;
  saldoDevedor: number;
}

export interface TabelaAmortizacao {
  primeiraParcela: number;
  ultimaParcela: number;
  totalJuros: number;
  totalPago: number;
  parcelas: Parcela[];
}

export interface SimulacaoResponse {
  nome: string;
  faixa: Faixa;
  banco: Banco;
  // A idade na contratação que definiu o prazo (titular ou participante mais velho, conforme o banco).
  idadeConsiderada: Idade;
  // Explicação da regra de prazo do banco.
  regraPrazo: string;
  prazoMeses: number;
  taxaAnual: number;
  taxaMensal: number;
  subsidio: number;
  entrada: number;
  valorFinanciado: number;
  price: TabelaAmortizacao;
  sac: TabelaAmortizacao;
}

// Regras do programa, como o backend devolve em GET /api/regras.
export interface RegraFaixa {
  faixa: Faixa;
  numero: number;
  rendaMaxima: number;
  taxaMinima: number;
  taxaMaxima: number;
  // zero nas faixas sem subsídio
  subsidioMaximo: number;
  valorMaximoImovel: number;
  bancos: Banco[];
}

// Prazo máximo para quem tem exatamente essa idade na contratação (exemplo calculado pela regra).
export interface ExemploPrazo {
  idade: number;
  meses: number;
}

// Regra de prazo de um banco, com exemplos calculados pela própria regra no backend.
export interface RegraPrazoBanco {
  banco: Banco;
  descricao: string;
  prazoMaximoMeses: number;
  exemplos: ExemploPrazo[];
}

export interface Regras {
  faixas: RegraFaixa[];
  // null quando a renda não se encaixa em nenhuma faixa
  faixaDoCliente: Faixa | null;
  idadeMinima: number;
  percentualMaximoFinanciado: number;
  prazos: RegraPrazoBanco[];
}
