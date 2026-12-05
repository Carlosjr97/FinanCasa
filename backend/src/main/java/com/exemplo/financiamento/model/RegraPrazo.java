package com.exemplo.financiamento.model;

// Como cada banco define o prazo máximo do financiamento a partir da idade.
// Cada banco tem a sua (veja Banco), porque os critérios de seguro e contratação podem variar.
public interface RegraPrazo {

	// Prazo máximo em meses para quem tem essa idade na data da contratação.
	// Lança RegraNegocioException quando a idade não permite financiar.
	int prazoMaximoMeses(Idade idade);

	// O maior prazo que a regra permite, para qualquer idade.
	int prazoMaximoAbsoluto();

	// Se a idade usada é a do participante mais velho do financiamento, e não só a do titular.
	boolean consideraParticipanteMaisVelho();

	// Texto curto que explica a regra na tela.
	String descricao();

}
