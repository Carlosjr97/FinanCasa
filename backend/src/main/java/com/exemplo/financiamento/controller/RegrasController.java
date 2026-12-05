package com.exemplo.financiamento.controller;

import java.math.BigDecimal;

import com.exemplo.financiamento.dto.RegrasResponse;
import com.exemplo.financiamento.service.RegrasService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// GET /api/regras devolve as regras do programa, lidas das mesmas constantes que a simulação usa.
// Com ?renda=..., também informa em qual faixa o cliente se encaixa.
@RestController
@RequestMapping("/api/regras")
public class RegrasController {

	private final RegrasService regras;

	public RegrasController(RegrasService regras) {
		this.regras = regras;
	}

	@GetMapping
	public RegrasResponse consultar(@RequestParam(required = false) BigDecimal renda) {
		return regras.consultar(renda);
	}

}
