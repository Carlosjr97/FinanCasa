package com.exemplo.financiamento.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.exemplo.financiamento.model.Banco;
import com.exemplo.financiamento.model.TipoRenda;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Positive;

// dataNascimentoParticipante: outro participante do financiamento (renda familiar), opcional.
// banco: opcional; sem ele, a simulação é feita pela Caixa.
// dataContratacao: data prevista da contratação, opcional; sem ela, vale a data de hoje.
public record SimulacaoRequest(
		@NotBlank String nome,
		@NotNull @Past LocalDate dataNascimento,
		@Past LocalDate dataNascimentoParticipante,
		@NotNull TipoRenda tipoRenda,
		@NotNull @Positive BigDecimal renda,
		@NotNull @Positive BigDecimal valorImovel,
		Banco banco,
		LocalDate dataContratacao) {
}
