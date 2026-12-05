package com.exemplo.financiamento.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Random;

import com.exemplo.financiamento.dto.SimulacaoRequest;
import com.exemplo.financiamento.dto.SimulacaoResponse;
import com.exemplo.financiamento.model.Banco;
import com.exemplo.financiamento.model.Faixa;
import com.exemplo.financiamento.model.Idade;
import com.exemplo.financiamento.model.TipoRenda;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimulacaoServiceTests {

	private static final BigDecimal IMOVEL = new BigDecimal("200000.00");

	private static final LocalDate CONTRATACAO = LocalDate.of(2026, 12, 5);

	private static final LocalDate NASCIMENTO_30_ANOS = LocalDate.of(1996, 12, 5);

	// Sorteio fixo: taxa e subsídio saem sempre na mesma fração do intervalo.
	private SimulacaoResponse simular(String renda, double sorteio) {
		return simular(renda, sorteio, null);
	}

	private SimulacaoResponse simular(String renda, double sorteio, Banco banco) {
		return simular(renda, sorteio, banco, NASCIMENTO_30_ANOS, null);
	}

	private SimulacaoResponse simular(String renda, double sorteio, Banco banco, LocalDate nascimento,
			LocalDate nascimentoParticipante) {
		Random fixo = new Random() {
			@Override
			public double nextDouble() {
				return sorteio;
			}
		};
		SimulacaoService service = new SimulacaoService(new RegrasService(fixo), new CalculoService());
		return service.simular(new SimulacaoRequest("Maria", nascimento, nascimentoParticipante, TipoRenda.PROPRIA,
				new BigDecimal(renda), IMOVEL, banco, CONTRATACAO));
	}

	private void validar(String renda, String imovel, LocalDate nascimento, LocalDate nascimentoParticipante) {
		SimulacaoService service = new SimulacaoService(new RegrasService(), new CalculoService());
		service.validar(new SimulacaoRequest("Maria", nascimento, nascimentoParticipante, TipoRenda.FAMILIAR,
				new BigDecimal(renda), new BigDecimal(imovel), null, CONTRATACAO));
	}

	private String campoDoErro(Runnable acao) {
		try {
			acao.run();
		}
		catch (RegraNegocioException e) {
			return e.getCampo();
		}
		throw new AssertionError("Era esperado um erro de regra");
	}

	@Test
	void validarAceitaDadosDentroDasRegras() {
		validar("5000.00", "275000.00", NASCIMENTO_30_ANOS, null);
	}

	// O caso relatado: renda de R$ 5.000 (faixa 2, teto de R$ 275 mil) e imóvel de R$ 300 mil.
	@Test
	void validarApontaOImovelAcimaDoTetoDaFaixa() {
		assertThatThrownBy(() -> validar("5000.00", "300000.00", NASCIMENTO_30_ANOS, null))
			.isInstanceOf(RegraNegocioException.class)
			.hasMessage("Com renda de até R$ 5.000,00 (faixa 2), o imóvel pode custar até R$ 275.000,00");
		assertThat(campoDoErro(() -> validar("5000.00", "300000.00", NASCIMENTO_30_ANOS, null))).isEqualTo("valorImovel");
	}

	@Test
	void validarApontaOCampoDeCadaErro() {
		assertThat(campoDoErro(() -> validar("13000.01", "200000.00", NASCIMENTO_30_ANOS, null))).isEqualTo("renda");
		assertThat(campoDoErro(() -> validar("5000.00", "200000.00", LocalDate.of(2010, 1, 1), null)))
			.isEqualTo("dataNascimento");
		assertThat(campoDoErro(() -> validar("5000.00", "200000.00", NASCIMENTO_30_ANOS, LocalDate.of(2010, 1, 1))))
			.isEqualTo("dataNascimentoParticipante");
		// Passou de 80 anos e 6 meses: o erro é de quem teve a idade considerada.
		assertThat(campoDoErro(() -> validar("5000.00", "200000.00", LocalDate.of(1940, 1, 1), null)))
			.isEqualTo("dataNascimento");
		assertThat(campoDoErro(() -> validar("5000.00", "200000.00", NASCIMENTO_30_ANOS, LocalDate.of(1940, 1, 1))))
			.isEqualTo("dataNascimentoParticipante");
	}

	@Test
	void semBancoInformadoSimulaPelaCaixa() {
		assertThat(simular("6000.00", 0.5).banco()).isEqualTo(Banco.CAIXA);
	}

	@Test
	void caixaCalculaOPrazoPeloLimiteDeIdadeDoSeguro() {
		// 50 anos e 3 meses = 603 meses; faltam 363 para 80 anos e 6 meses.
		SimulacaoResponse r = simular("6000.00", 0.5, Banco.CAIXA, LocalDate.of(1976, 9, 5), null);
		assertThat(r.idadeConsiderada()).isEqualTo(new Idade(50, 3));
		assertThat(r.prazoMeses()).isEqualTo(363);
	}

	@Test
	void itauCalculaOPrazoPelaIdadeEmAnosEMesesNaContratacao() {
		// 50 anos e 3 meses = 603 meses; faltam 363 para 80 anos e 6 meses.
		SimulacaoResponse r = simular("6000.00", 0.5, Banco.ITAU, LocalDate.of(1976, 9, 5), null);
		assertThat(r.idadeConsiderada()).isEqualTo(new Idade(50, 3));
		assertThat(r.prazoMeses()).isEqualTo(363);
		assertThat(r.price().parcelas()).hasSize(363);
		assertThat(r.sac().parcelas()).hasSize(363);
		assertThat(r.regraPrazo()).contains("80 anos e 6 meses");
	}

	@Test
	void itauUsaOParticipanteMaisVelho() {
		SimulacaoResponse r = simular("6000.00", 0.5, Banco.ITAU, NASCIMENTO_30_ANOS, LocalDate.of(1966, 12, 5));
		assertThat(r.idadeConsiderada()).isEqualTo(new Idade(60, 0));
		assertThat(r.prazoMeses()).isEqualTo(246);
	}

	@Test
	void itauRecusaQuemPassouDoLimiteDeIdade() {
		assertThatThrownBy(() -> simular("6000.00", 0.5, Banco.ITAU, LocalDate.of(1946, 6, 5), null))
			.isInstanceOf(RegraNegocioException.class)
			.hasMessageContaining("80 anos e 6 meses");
	}

	@Test
	void itauNaFaixa3TemOsMesmosValoresDaCaixa() {
		SimulacaoResponse caixa = simular("6000.00", 0.5, Banco.CAIXA);
		SimulacaoResponse itau = simular("6000.00", 0.5, Banco.ITAU);
		assertThat(itau.banco()).isEqualTo(Banco.ITAU);
		assertThat(itau.taxaAnual()).isEqualByComparingTo(caixa.taxaAnual());
		assertThat(itau.valorFinanciado()).isEqualByComparingTo(caixa.valorFinanciado());
		assertThat(itau.entrada()).isEqualByComparingTo(caixa.entrada());
		assertThat(itau.price().totalPago()).isEqualByComparingTo(caixa.price().totalPago());
	}

	@Test
	void itauForaDaFaixa3EhRecusado() {
		assertThatThrownBy(() -> simular("3000.00", 0.5, Banco.ITAU)).isInstanceOf(RegraNegocioException.class)
			.hasMessage("Itaú não atende a faixa 1");
	}

	@Test
	void semSubsidioAEntradaEh20PorCentoDoImovel() {
		SimulacaoResponse r = simular("6000.00", 0.5);
		assertThat(r.faixa()).isEqualTo(Faixa.FAIXA_3);
		assertThat(r.subsidio()).isEqualByComparingTo("0");
		assertThat(r.valorFinanciado()).isEqualByComparingTo("160000.00");
		assertThat(r.entrada()).isEqualByComparingTo("40000.00");
	}

	@Test
	void subsidioAbateDoPrecoEDiminuiAEntrada() {
		// R$ 200.000 - R$ 32.500 = R$ 167.500 a pagar; a Caixa financia R$ 160.000 (80% do preço).
		SimulacaoResponse r = simular("3000.00", 0.5);
		assertThat(r.subsidio()).isEqualByComparingTo("32500.00");
		assertThat(r.valorFinanciado()).isEqualByComparingTo("160000.00");
		assertThat(r.entrada()).isEqualByComparingTo("7500.00");
	}

	@Test
	void subsidioMaiorQue20PorCentoZeraAEntradaEReduzOFinanciamento() {
		// R$ 200.000 - R$ 58.500 = R$ 141.500 a pagar, menos que os 80% que a Caixa financiaria.
		SimulacaoResponse r = simular("3000.00", 0.9);
		assertThat(r.subsidio()).isEqualByComparingTo("58500.00");
		assertThat(r.entrada()).isEqualByComparingTo("0");
		assertThat(r.valorFinanciado()).isEqualByComparingTo("141500.00");
	}

	@Test
	void entradaSubsidioEFinanciamentoSomamOValorDoImovel() {
		for (double sorteio : new double[] { 0.0, 0.1, 0.3, 0.5, 0.9, 0.999 }) {
			SimulacaoResponse r = simular("4000.00", sorteio);
			assertThat(r.entrada().add(r.subsidio()).add(r.valorFinanciado())).isEqualByComparingTo(IMOVEL);
			assertThat(r.price().parcelas()).hasSize(r.prazoMeses());
			assertThat(r.sac().parcelas().getLast().saldoDevedor()).isEqualByComparingTo("0");
			// Os totais fecham no centavo nos dois sistemas.
			assertThat(r.price().totalPago()).isEqualByComparingTo(r.valorFinanciado().add(r.price().totalJuros()));
			assertThat(r.sac().totalPago()).isEqualByComparingTo(r.valorFinanciado().add(r.sac().totalJuros()));
		}
	}

}
