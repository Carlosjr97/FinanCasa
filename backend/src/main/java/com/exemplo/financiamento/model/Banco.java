package com.exemplo.financiamento.model;

// Banco que faz a simulação. A Caixa atende todas as faixas; o Itaú, só a faixa 3.
// Cada banco tem a sua regra de prazo, porque os critérios de seguro e contratação podem variar.
public enum Banco {

	// Seguro habitacional: até 420 meses, e a idade do segurado somada ao prazo até 80 anos e 6 meses.
	CAIXA("Caixa", new PrazoPorLimiteDeIdade(420, 80, 6)),

	// Seguro habitacional do Itaú: mesmo limite de 420 meses e de 80 anos e 6 meses.
	ITAU("Itaú", new PrazoPorLimiteDeIdade(420, 80, 6));

	private final String nome;

	private final RegraPrazo regraPrazo;

	Banco(String nome, RegraPrazo regraPrazo) {
		this.nome = nome;
		this.regraPrazo = regraPrazo;
	}

	public String getNome() {
		return nome;
	}

	public RegraPrazo getRegraPrazo() {
		return regraPrazo;
	}

}
