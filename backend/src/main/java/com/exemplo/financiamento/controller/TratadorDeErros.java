package com.exemplo.financiamento.controller;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import com.exemplo.financiamento.service.RegraNegocioException;

import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Transforma os erros em respostas 400 com { mensagem, campo }. campo é o nome do campo do formulário
// com problema, para a tela mostrar a mensagem embaixo dele; fica de fora quando o erro não é de um campo.
@RestControllerAdvice
public class TratadorDeErros {

	@ExceptionHandler(RegraNegocioException.class)
	public ResponseEntity<Map<String, String>> regra(RegraNegocioException e) {
		return ResponseEntity.badRequest().body(corpo(e.getMessage(), e.getCampo()));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<Map<String, String>> validacao(MethodArgumentNotValidException e) {
		String mensagem = e.getBindingResult()
			.getFieldErrors()
			.stream()
			.map(campo -> campo.getField() + ": " + campo.getDefaultMessage())
			.collect(Collectors.joining("; "));
		FieldError primeiro = e.getBindingResult().getFieldError();
		return ResponseEntity.badRequest().body(corpo(mensagem, primeiro != null ? primeiro.getField() : null));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<Map<String, String>> corpoInvalido(HttpMessageNotReadableException e) {
		return ResponseEntity.badRequest().body(corpo("Dados da simulação inválidos", null));
	}

	private Map<String, String> corpo(String mensagem, String campo) {
		Map<String, String> corpo = new LinkedHashMap<>();
		corpo.put("mensagem", mensagem);
		if (campo != null) {
			corpo.put("campo", campo);
		}
		return corpo;
	}

}
