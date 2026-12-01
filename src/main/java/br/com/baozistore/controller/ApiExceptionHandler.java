package br.com.baozistore.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/** Padroniza as respostas de erro da API em JSON: {"status": ..., "erro": "...", ...}. */
@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(ResponseStatusException.class)
	public ResponseEntity<Map<String, Object>> tratarStatus(ResponseStatusException ex) {
		Map<String, Object> corpo = new LinkedHashMap<>();
		corpo.put("status", ex.getStatusCode().value());
		corpo.put("erro", ex.getReason());
		return ResponseEntity.status(ex.getStatusCode()).body(corpo);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<Map<String, Object>> tratarValidacao(MethodArgumentNotValidException ex) {
		Map<String, String> campos = new LinkedHashMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(erro -> campos.putIfAbsent(erro.getField(), erro.getDefaultMessage()));
		Map<String, Object> corpo = new LinkedHashMap<>();
		corpo.put("status", HttpStatus.BAD_REQUEST.value());
		corpo.put("erro", "Dados inválidos");
		corpo.put("campos", campos);
		return ResponseEntity.badRequest().body(corpo);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<Map<String, Object>> tratarJsonInvalido(HttpMessageNotReadableException ex) {
		Map<String, Object> corpo = new LinkedHashMap<>();
		corpo.put("status", HttpStatus.BAD_REQUEST.value());
		corpo.put("erro", "Corpo da requisição inválido: JSON malformado ou campo com tipo incorreto");
		return ResponseEntity.badRequest().body(corpo);
	}
}
