package com.exemplo.financiamento.model;

import com.exemplo.financiamento.service.RegraNegocioException;

// Prazo calculado pela regra do seguro habitacional: a idade na contratação somada ao prazo
// não pode passar de um limite (ex.: 80 anos e 6 meses), e o prazo nunca passa de prazoMaximo.
// Prazo = mínimo entre prazoMaximo e os meses que faltam para chegar ao limite.
public record PrazoPorLimiteDeIdade(int prazoMaximo, int limiteAnos, int limiteMeses) implements RegraPrazo {

	public int limiteEmMeses() {
		return limiteAnos * 12 + limiteMeses;
	}

	@Override
	public int prazoMaximoMeses(Idade idade) {
		int restante = limiteEmMeses() - idade.emMeses();
		if (restante <= 0) {
			throw new RegraNegocioException("Pela regra do seguro habitacional, a idade somada ao prazo não pode passar de "
					+ textoLimite() + ". Com a idade informada não é possível financiar.");
		}
		return Math.min(prazoMaximo, restante);
	}

	@Override
	public int prazoMaximoAbsoluto() {
		return prazoMaximo;
	}

	@Override
	public boolean consideraParticipanteMaisVelho() {
		return true;
	}

	@Override
	public String descricao() {
		return "Prazo de até " + prazoMaximo + " meses, com a idade do participante mais velho somada ao prazo até "
				+ textoLimite() + " (seguro habitacional).";
	}

	private String textoLimite() {
		return limiteAnos + " anos" + (limiteMeses > 0 ? " e " + limiteMeses + " meses" : "");
	}

}
