package com.exemplo.financiamento.dto;

import java.util.List;

import com.exemplo.financiamento.model.Banco;

// A regra de prazo de um banco, como a tela de regras mostra, com exemplos calculados pela própria regra.
public record RegraPrazoBanco(Banco banco, String descricao, int prazoMaximoMeses, List<ExemploPrazo> exemplos) {
}
