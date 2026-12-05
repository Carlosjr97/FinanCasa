package com.exemplo.financiamento.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import com.exemplo.financiamento.dto.ExemploPrazo;
import com.exemplo.financiamento.dto.RegraFaixa;
import com.exemplo.financiamento.dto.RegraPrazoBanco;
import com.exemplo.financiamento.dto.RegrasResponse;
import com.exemplo.financiamento.model.Banco;
import com.exemplo.financiamento.model.Faixa;
import com.exemplo.financiamento.model.Idade;
import com.exemplo.financiamento.model.RegraPrazo;

import org.springframework.stereotype.Service;

@Service
public class RegrasService {

	private static final BigDecimal SUBSIDIO_MAXIMO = new BigDecimal("65000.00");

	private static final BigDecimal COTA_MAXIMA_FINANCIAMENTO = new BigDecimal("0.80");

	// Idade mínima para contratar, para o titular e para o outro participante, em qualquer banco.
	private static final int IDADE_MINIMA = 18;

	// Idades usadas nos exemplos de prazo da tela de regras.
	private static final List<Integer> IDADES_DE_EXEMPLO = List.of(18, 30, 40, 45, 50, 55, 60, 65, 70);

	private final Random random;

	public RegrasService() {
		this(new Random());
	}

	// Permite fixar o sorteio nos testes.
	RegrasService(Random random) {
		this.random = random;
	}

	// Idade, na data da contratação, que define o prazo. Se a regra do banco pede, é a do participante
	// mais velho; senão, a do titular. Todos os participantes precisam ter a idade mínima.
	public Idade idadeConsiderada(Banco banco, LocalDate nascimentoTitular, LocalDate nascimentoParticipante,
			LocalDate contratacao) {
		Idade titular = idadeNaContratacao(nascimentoTitular, contratacao, "O titular", "dataNascimento");
		if (nascimentoParticipante == null) {
			return titular;
		}
		Idade participante = idadeNaContratacao(nascimentoParticipante, contratacao, "O outro participante",
				"dataNascimentoParticipante");
		boolean usarParticipante = banco.getRegraPrazo().consideraParticipanteMaisVelho()
				&& participante.maisVelhaQue(titular);
		return usarParticipante ? participante : titular;
	}

	// Prazo máximo em meses pela regra de prazo do banco.
	public int prazoMeses(Banco banco, Idade idade) {
		return banco.getRegraPrazo().prazoMaximoMeses(idade);
	}

	private Idade idadeNaContratacao(LocalDate nascimento, LocalDate contratacao, String quem, String campo) {
		if (!nascimento.isBefore(contratacao)) {
			throw new RegraNegocioException("A data de nascimento precisa ser anterior à data da contratação", campo);
		}
		Idade idade = Idade.entre(nascimento, contratacao);
		if (idade.anos() < IDADE_MINIMA) {
			throw new RegraNegocioException(quem + " precisa ter ao menos " + IDADE_MINIMA
					+ " anos na data da contratação", campo);
		}
		return idade;
	}

	// Cada faixa tem um teto para o preço do imóvel; o valor exato do teto ainda é aceito.
	public void validarValorImovel(Faixa faixa, BigDecimal valorImovel) {
		if (valorImovel.compareTo(faixa.getValorMaximoImovel()) > 0) {
			throw new RegraNegocioException(String.format(Locale.of("pt", "BR"),
					"Com renda de até R$ %,.2f (faixa %d), o imóvel pode custar até R$ %,.2f", faixa.getRendaMaxima(),
					faixa.ordinal() + 1, faixa.getValorMaximoImovel()),
					"valorImovel");
		}
	}

	// A Caixa atende todas as faixas. O Itaú atende só a faixa 3, com as mesmas regras da Caixa.
	public List<Banco> bancosDisponiveis(Faixa faixa) {
		return faixa == Faixa.FAIXA_3 ? List.of(Banco.CAIXA, Banco.ITAU) : List.of(Banco.CAIXA);
	}

	// Sem banco informado, a simulação é feita pela Caixa.
	public Banco definirBanco(Faixa faixa, Banco banco) {
		if (banco == null) {
			return Banco.CAIXA;
		}
		if (!bancosDisponiveis(faixa).contains(banco)) {
			throw new RegraNegocioException(banco.getNome() + " não atende a faixa " + (faixa.ordinal() + 1));
		}
		return banco;
	}

	public BigDecimal sortearTaxaAnual(Faixa faixa) {
		double taxa = faixa.getTaxaMinima()
				+ random.nextDouble() * (faixa.getTaxaMaxima() - faixa.getTaxaMinima());
		return BigDecimal.valueOf(taxa).setScale(2, RoundingMode.HALF_UP);
	}

	// Teto do sorteio de subsídio na faixa; zero nas faixas que não têm subsídio.
	public BigDecimal subsidioMaximo(Faixa faixa) {
		return faixa.isTemSubsidio() ? SUBSIDIO_MAXIMO : BigDecimal.ZERO.setScale(2);
	}

	public BigDecimal sortearSubsidio(Faixa faixa, BigDecimal valorImovel) {
		if (!faixa.isTemSubsidio()) {
			return BigDecimal.ZERO.setScale(2);
		}
		BigDecimal sorteado = BigDecimal.valueOf(random.nextDouble() * SUBSIDIO_MAXIMO.doubleValue())
			.setScale(2, RoundingMode.HALF_UP);
		return sorteado.min(valorImovel);
	}

	// O banco financia no máximo 80% do valor original do imóvel.
	public BigDecimal financiamentoMaximo(BigDecimal valorImovel) {
		return valorImovel.multiply(COTA_MAXIMA_FINANCIAMENTO).setScale(2, RoundingMode.HALF_UP);
	}

	// Monta as regras para a tela, a partir das mesmas constantes usadas na simulação.
	public RegrasResponse consultar(BigDecimal renda) {
		List<RegraFaixa> faixas = Arrays.stream(Faixa.values())
			.map(faixa -> new RegraFaixa(faixa, faixa.ordinal() + 1, faixa.getRendaMaxima(), faixa.getTaxaMinima(),
					faixa.getTaxaMaxima(), subsidioMaximo(faixa), faixa.getValorMaximoImovel(),
					bancosDisponiveis(faixa)))
			.toList();
		List<RegraPrazoBanco> prazos = Arrays.stream(Banco.values()).map(banco -> {
			RegraPrazo regra = banco.getRegraPrazo();
			// Os exemplos saem da própria regra, então a tela nunca fica diferente do cálculo.
			List<ExemploPrazo> exemplos = IDADES_DE_EXEMPLO.stream()
				.map(idade -> new ExemploPrazo(idade, regra.prazoMaximoMeses(new Idade(idade, 0))))
				.toList();
			return new RegraPrazoBanco(banco, regra.descricao(), regra.prazoMaximoAbsoluto(), exemplos);
		}).toList();
		return new RegrasResponse(faixas, faixaDaRenda(renda), IDADE_MINIMA,
				COTA_MAXIMA_FINANCIAMENTO.movePointRight(2).stripTrailingZeros(), prazos);
	}

	// Renda ausente, zerada ou acima do programa não tem faixa: a tela apenas não destaca nenhuma.
	private Faixa faixaDaRenda(BigDecimal renda) {
		if (renda == null || renda.signum() <= 0) {
			return null;
		}
		try {
			return Faixa.de(renda);
		}
		catch (RegraNegocioException e) {
			return null;
		}
	}

}
