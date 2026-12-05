package com.exemplo.financiamento.dto;

import java.math.BigDecimal;
import java.util.List;

import com.exemplo.financiamento.model.Banco;
import com.exemplo.financiamento.model.Faixa;

// As condições de uma faixa, como a tela de regras mostra. subsidioMaximo é zero nas faixas sem subsídio.
public record RegraFaixa(Faixa faixa, int numero, BigDecimal rendaMaxima, double taxaMinima, double taxaMaxima,
		BigDecimal subsidioMaximo, BigDecimal valorMaximoImovel, List<Banco> bancos) {
}
