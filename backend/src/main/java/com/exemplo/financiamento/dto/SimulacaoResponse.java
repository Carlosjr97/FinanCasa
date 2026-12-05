package com.exemplo.financiamento.dto;

import java.math.BigDecimal;

import com.exemplo.financiamento.model.Banco;
import com.exemplo.financiamento.model.Faixa;
import com.exemplo.financiamento.model.Idade;

// idadeConsiderada: a idade na data da contratação que definiu o prazo (titular ou participante mais velho).
// regraPrazo: explicação da regra de prazo do banco, para a tela.
public record SimulacaoResponse(String nome, Faixa faixa, Banco banco, Idade idadeConsiderada, String regraPrazo,
		int prazoMeses, BigDecimal taxaAnual, BigDecimal taxaMensal, BigDecimal subsidio, BigDecimal entrada,
		BigDecimal valorFinanciado, TabelaAmortizacao price, TabelaAmortizacao sac) {
}
