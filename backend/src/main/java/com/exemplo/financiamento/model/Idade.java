package com.exemplo.financiamento.model;

import java.time.LocalDate;
import java.time.Period;

// Idade em anos e meses completos numa data (os dias que sobram não contam como mês).
public record Idade(int anos, int meses) {

	public static Idade entre(LocalDate nascimento, LocalDate data) {
		Period periodo = Period.between(nascimento, data);
		return new Idade(periodo.getYears(), periodo.getMonths());
	}

	public int emMeses() {
		return anos * 12 + meses;
	}

	public boolean maisVelhaQue(Idade outra) {
		return emMeses() > outra.emMeses();
	}

}
