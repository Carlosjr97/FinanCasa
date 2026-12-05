package com.exemplo.financiamento.dto;

import java.math.BigDecimal;
import java.util.List;

import com.exemplo.financiamento.model.Faixa;

// Tudo o que a tela de regras precisa. faixaDoCliente é nula quando a renda não foi informada
// ou passa do limite do programa.
public record RegrasResponse(List<RegraFaixa> faixas, Faixa faixaDoCliente, int idadeMinima,
		BigDecimal percentualMaximoFinanciado, List<RegraPrazoBanco> prazos) {
}
