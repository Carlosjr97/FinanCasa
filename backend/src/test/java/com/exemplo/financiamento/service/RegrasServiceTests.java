package com.exemplo.financiamento.service;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.exemplo.financiamento.dto.ExemploPrazo;
import com.exemplo.financiamento.dto.RegraFaixa;
import com.exemplo.financiamento.dto.RegraPrazoBanco;
import com.exemplo.financiamento.dto.RegrasResponse;
import com.exemplo.financiamento.model.Banco;
import com.exemplo.financiamento.model.Faixa;
import com.exemplo.financiamento.model.Idade;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegrasServiceTests {

	private final RegrasService regras = new RegrasService();

	private static final LocalDate CONTRATACAO = LocalDate.of(2026, 12, 5);

	// Seguro habitacional, nos dois bancos: mínimo entre 420 meses e o que falta para 80 anos e 6 meses
	// (966 meses de idade). Inclui a tabela de referência: 18, 30, 40, 45, 50, 55, 60, 65 e 70 anos.
	@ParameterizedTest
	@CsvSource({ "CAIXA,18,0,420", "CAIXA,30,0,420", "CAIXA,40,0,420", "CAIXA,45,0,420", "CAIXA,45,6,420",
			"CAIXA,45,7,419", "CAIXA,50,0,366", "CAIXA,50,3,363", "CAIXA,55,0,306", "CAIXA,60,0,246",
			"CAIXA,65,0,186", "CAIXA,70,0,126", "CAIXA,80,0,6", "CAIXA,80,5,1",
			"ITAU,18,0,420", "ITAU,30,0,420", "ITAU,40,0,420", "ITAU,45,0,420", "ITAU,45,6,420", "ITAU,45,7,419",
			"ITAU,50,0,366", "ITAU,50,3,363", "ITAU,55,0,306", "ITAU,60,0,246", "ITAU,65,0,186", "ITAU,70,0,126",
			"ITAU,80,0,6", "ITAU,80,5,1" })
	void prazoPeloLimiteDeIdadeDoSeguro(Banco banco, int anos, int meses, int prazo) {
		assertThat(regras.prazoMeses(banco, new Idade(anos, meses))).isEqualTo(prazo);
	}

	@ParameterizedTest
	@CsvSource({ "CAIXA,80,6", "CAIXA,80,7", "CAIXA,85,0", "ITAU,80,6", "ITAU,80,7", "ITAU,85,0" })
	void naoFinanciaQuemJaChegouAoLimiteDeIdade(Banco banco, int anos, int meses) {
		assertThatThrownBy(() -> regras.prazoMeses(banco, new Idade(anos, meses)))
			.isInstanceOf(RegraNegocioException.class)
			.hasMessageContaining("80 anos e 6 meses");
	}

	@ParameterizedTest
	@EnumSource(Banco.class)
	void prazoNuncaPassaDe420NemFicaNegativo(Banco banco) {
		for (int meses = 18 * 12; meses < 966; meses++) {
			int prazo = regras.prazoMeses(banco, new Idade(meses / 12, meses % 12));
			assertThat(prazo).isBetween(1, 420);
			assertThat(meses + prazo).isLessThanOrEqualTo(966);
		}
	}

	// Aniversário de 50 anos em 05/12/2026: na véspera ainda são 49 anos e 11 meses.
	@ParameterizedTest
	@CsvSource({ "1976-12-05,50,0,366", "1976-12-06,49,11,367", "1976-11-05,50,1,365", "1976-11-06,50,0,366" })
	void idadeContaAnosEMesesCompletosNaDataDaContratacao(LocalDate nascimento, int anos, int meses, int prazo) {
		for (Banco banco : Banco.values()) {
			Idade idade = regras.idadeConsiderada(banco, nascimento, null, CONTRATACAO);
			assertThat(idade).isEqualTo(new Idade(anos, meses));
			assertThat(regras.prazoMeses(banco, idade)).isEqualTo(prazo);
		}
	}

	@ParameterizedTest
	@EnumSource(Banco.class)
	void usaAIdadeDoParticipanteMaisVelho(Banco banco) {
		LocalDate titular = LocalDate.of(1996, 12, 5); // 30 anos
		LocalDate participante = LocalDate.of(1971, 12, 5); // 55 anos
		assertThat(regras.idadeConsiderada(banco, titular, participante, CONTRATACAO)).isEqualTo(new Idade(55, 0));
		assertThat(regras.idadeConsiderada(banco, participante, titular, CONTRATACAO)).isEqualTo(new Idade(55, 0));
	}

	@Test
	void menorDeIdadeNaoFinancia() {
		// 18 anos completos só em 06/12/2026.
		assertThatThrownBy(() -> regras.idadeConsiderada(Banco.CAIXA, LocalDate.of(2008, 12, 6), null, CONTRATACAO))
			.isInstanceOf(RegraNegocioException.class)
			.hasMessageContaining("18 anos");
		assertThat(regras.idadeConsiderada(Banco.CAIXA, LocalDate.of(2008, 12, 5), null, CONTRATACAO))
			.isEqualTo(new Idade(18, 0));
	}

	@Test
	void participanteMenorDeIdadeNaoFinancia() {
		assertThatThrownBy(() -> regras.idadeConsiderada(Banco.ITAU, LocalDate.of(1990, 1, 1), LocalDate.of(2010, 1, 1),
				CONTRATACAO))
			.isInstanceOf(RegraNegocioException.class)
			.hasMessageContaining("outro participante");
	}

	@Test
	void nascimentoDepoisDaContratacaoEhRecusado() {
		assertThatThrownBy(() -> regras.idadeConsiderada(Banco.CAIXA, CONTRATACAO, null, CONTRATACAO))
			.isInstanceOf(RegraNegocioException.class);
	}

	@ParameterizedTest
	@CsvSource({ "3200.00,FAIXA_1", "3200.01,FAIXA_2", "5000.00,FAIXA_2", "5000.01,FAIXA_3", "9600.00,FAIXA_3",
			"9600.01,FAIXA_4", "13000.00,FAIXA_4" })
	void faixaPorRenda(String renda, Faixa faixa) {
		assertThat(Faixa.de(new BigDecimal(renda))).isEqualTo(faixa);
	}

	@Test
	void rendaAcimaDoTetoFicaForaDoPrograma() {
		assertThatThrownBy(() -> Faixa.de(new BigDecimal("13000.01"))).isInstanceOf(RegraNegocioException.class);
	}

	@ParameterizedTest
	@CsvSource({ "FAIXA_1,275000.00", "FAIXA_2,275000.00", "FAIXA_3,400000.00", "FAIXA_4,600000.00" })
	void imovelNoTetoDaFaixaEhAceito(Faixa faixa, String valorImovel) {
		assertThatCode(() -> regras.validarValorImovel(faixa, new BigDecimal(valorImovel))).doesNotThrowAnyException();
	}

	@ParameterizedTest
	@CsvSource({ "FAIXA_1,275000.01", "FAIXA_2,275000.01", "FAIXA_3,400000.01", "FAIXA_4,600000.01" })
	void imovelAcimaDoTetoDaFaixaEhRecusado(Faixa faixa, String valorImovel) {
		assertThatThrownBy(() -> regras.validarValorImovel(faixa, new BigDecimal(valorImovel)))
			.isInstanceOf(RegraNegocioException.class);
	}

	@Test
	void mensagemDoTetoInformaAFaixaEOValor() {
		assertThatThrownBy(() -> regras.validarValorImovel(Faixa.FAIXA_3, new BigDecimal("450000.00")))
			.hasMessage("Com renda de até R$ 9.600,00 (faixa 3), o imóvel pode custar até R$ 400.000,00");
	}

	@Test
	void taxaSorteadaFicaDentroDaFaixa() {
		for (Faixa faixa : Faixa.values()) {
			for (int i = 0; i < 1000; i++) {
				double taxa = regras.sortearTaxaAnual(faixa).doubleValue();
				assertThat(taxa).isBetween(faixa.getTaxaMinima(), faixa.getTaxaMaxima());
			}
		}
	}

	@Test
	void faixa4TemTaxaFixa() {
		assertThat(regras.sortearTaxaAnual(Faixa.FAIXA_4)).isEqualByComparingTo("10.00");
	}

	@Test
	void subsidioSoNasFaixas1e2() {
		BigDecimal saldo = new BigDecimal("160000.00");
		for (int i = 0; i < 1000; i++) {
			assertThat(regras.sortearSubsidio(Faixa.FAIXA_1, saldo)).isBetween(BigDecimal.ZERO,
					new BigDecimal("65000.00"));
			assertThat(regras.sortearSubsidio(Faixa.FAIXA_2, saldo)).isBetween(BigDecimal.ZERO,
					new BigDecimal("65000.00"));
		}
		assertThat(regras.sortearSubsidio(Faixa.FAIXA_3, saldo)).isEqualByComparingTo("0");
		assertThat(regras.sortearSubsidio(Faixa.FAIXA_4, saldo)).isEqualByComparingTo("0");
	}

	@Test
	void subsidioNaoPassaDoSaldoAFinanciar() {
		BigDecimal saldo = new BigDecimal("100.00");
		for (int i = 0; i < 1000; i++) {
			assertThat(regras.sortearSubsidio(Faixa.FAIXA_1, saldo)).isLessThanOrEqualTo(saldo);
		}
	}

	@Test
	void semBancoInformadoEhCaixa() {
		for (Faixa faixa : Faixa.values()) {
			assertThat(regras.definirBanco(faixa, null)).isEqualTo(Banco.CAIXA);
		}
	}

	@Test
	void caixaAtendeTodasAsFaixas() {
		for (Faixa faixa : Faixa.values()) {
			assertThat(regras.definirBanco(faixa, Banco.CAIXA)).isEqualTo(Banco.CAIXA);
		}
	}

	@Test
	void itauAtendeAFaixa3() {
		assertThat(regras.definirBanco(Faixa.FAIXA_3, Banco.ITAU)).isEqualTo(Banco.ITAU);
	}

	@ParameterizedTest
	@CsvSource({ "FAIXA_1,1", "FAIXA_2,2", "FAIXA_4,4" })
	void itauNaoAtendeAsOutrasFaixas(Faixa faixa, int numero) {
		assertThatThrownBy(() -> regras.definirBanco(faixa, Banco.ITAU)).isInstanceOf(RegraNegocioException.class)
			.hasMessage("Itaú não atende a faixa " + numero);
	}

	@Test
	void regrasListamAsQuatroFaixasComAsCondicoesDaSimulacao() {
		RegrasResponse r = regras.consultar(null);
		assertThat(r.faixas()).hasSize(4);
		RegraFaixa faixa3 = r.faixas().get(2);
		assertThat(faixa3.numero()).isEqualTo(3);
		assertThat(faixa3.rendaMaxima()).isEqualByComparingTo("9600.00");
		assertThat(faixa3.taxaMinima()).isEqualTo(7.66);
		assertThat(faixa3.taxaMaxima()).isEqualTo(8.16);
		assertThat(faixa3.subsidioMaximo()).isEqualByComparingTo("0");
		assertThat(faixa3.valorMaximoImovel()).isEqualByComparingTo("400000.00");
		assertThat(faixa3.bancos()).containsExactly(Banco.CAIXA, Banco.ITAU);
		assertThat(r.faixas().get(0).subsidioMaximo()).isEqualByComparingTo("65000.00");
		assertThat(r.faixas().get(0).bancos()).containsExactly(Banco.CAIXA);
		assertThat(r.idadeMinima()).isEqualTo(18);
		assertThat(r.percentualMaximoFinanciado()).isEqualByComparingTo("80");
		assertThat(r.prazos()).extracting(RegraPrazoBanco::banco).containsExactly(Banco.CAIXA, Banco.ITAU);
		for (RegraPrazoBanco prazo : r.prazos()) {
			assertThat(prazo.prazoMaximoMeses()).isEqualTo(420);
			assertThat(prazo.descricao()).contains("420 meses", "80 anos e 6 meses");
			// A tabela de referência do seguro habitacional.
			assertThat(prazo.exemplos()).containsExactly(new ExemploPrazo(18, 420), new ExemploPrazo(30, 420),
					new ExemploPrazo(40, 420), new ExemploPrazo(45, 420), new ExemploPrazo(50, 366),
					new ExemploPrazo(55, 306), new ExemploPrazo(60, 246), new ExemploPrazo(65, 186),
					new ExemploPrazo(70, 126));
		}
	}

	@ParameterizedTest
	@CsvSource({ "3000.00,FAIXA_1", "5000.00,FAIXA_2", "7000.00,FAIXA_3", "13000.00,FAIXA_4" })
	void regrasIndicamAFaixaDoCliente(String renda, Faixa faixa) {
		assertThat(regras.consultar(new BigDecimal(renda)).faixaDoCliente()).isEqualTo(faixa);
	}

	@ParameterizedTest
	@CsvSource(value = { "NULL", "0", "13000.01" }, nullValues = "NULL")
	void rendaSemFaixaNaoDestacaNenhuma(String renda) {
		BigDecimal valor = renda == null ? null : new BigDecimal(renda);
		assertThat(regras.consultar(valor).faixaDoCliente()).isNull();
	}

	@Test
	void exemplosDaTelaBatemComOsDaSimulacao() {
		for (RegraPrazoBanco prazo : regras.consultar(null).prazos()) {
			for (ExemploPrazo exemplo : prazo.exemplos()) {
				assertThat(regras.prazoMeses(prazo.banco(), new Idade(exemplo.idade(), 0))).isEqualTo(exemplo.meses());
			}
		}
	}

	@Test
	void bancoFinanciaAte80PorCentoDoImovel() {
		assertThat(regras.financiamentoMaximo(new BigDecimal("200000.00"))).isEqualByComparingTo("160000.00");
	}

}
