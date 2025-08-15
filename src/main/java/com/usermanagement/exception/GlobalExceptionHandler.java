package com.usermanagement.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;

import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

	@ExceptionHandler(CustomException.class)
	public ResponseEntity<Map<String, Object>> handleCustomException(CustomException ex, WebRequest request) {
		log.error("CustomException occurred: {}\nPath: {}", ex.getMessage(), request.getDescription(false));
		Map<String, Object> errorResponse = new HashMap<>();
		errorResponse.put("timestamp", LocalDateTime.now().toString());
		errorResponse.put("status", ex.getStatus().value());
		errorResponse.put("error", ex.getStatus().getReasonPhrase());
		errorResponse.put("message", ex.getMessage());
		errorResponse.put("path", request.getDescription(false).replace("uri=", ""));
		return new ResponseEntity<>(errorResponse, ex.getStatus());
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex, WebRequest request) {
		log.error("Unexpected error occurred: {}\nStack Trace: ", ex.getMessage(), ex);
		Map<String, Object> errorResponse = new HashMap<>();
		errorResponse.put("timestamp", LocalDateTime.now().toString());
		errorResponse.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
		errorResponse.put("error", HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase());
		errorResponse.put("message", "An unexpected error occurred");
		errorResponse.put("path", request.getDescription(false).replace("uri=", ""));
		return new ResponseEntity<>(errorResponse, HttpStatus.INTERNAL_SERVER_ERROR);
	}
}