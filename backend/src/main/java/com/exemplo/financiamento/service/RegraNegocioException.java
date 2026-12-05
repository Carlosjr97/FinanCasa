package com.exemplo.financiamento.service;

// Erro de regra de negócio. campo é o nome do campo do formulário que causou o erro (ex.: "valorImovel"),
// para a tela mostrar a mensagem no lugar certo; é nulo quando o erro não é de um campo só.
public class RegraNegocioException extends RuntimeException {

	private final String campo;

	public RegraNegocioException(String mensagem) {
		this(mensagem, null);
	}

	public RegraNegocioException(String mensagem, String campo) {
		super(mensagem);
		this.campo = campo;
	}

	public String getCampo() {
		return campo;
	}

	// O mesmo erro, apontando para outro campo.
	public RegraNegocioException noCampo(String outroCampo) {
		return new RegraNegocioException(getMessage(), outroCampo);
	}

}
