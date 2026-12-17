package io.jh.demo.main;

import java.util.stream.Collectors;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ApiErrorResponse> handleAuthenticationFailure() {
		return response(HttpStatus.UNAUTHORIZED, "Invalid user ID or password");
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiErrorResponse> handleAccessDenied() {
		return response(HttpStatus.FORBIDDEN, "You are not allowed to access this resource");
	}

	@ExceptionHandler(ResponseStatusException.class)
	public ResponseEntity<ApiErrorResponse> handleResponseStatus(ResponseStatusException exception) {
		HttpStatusCode status = exception.getStatusCode();
		String message = exception.getReason();
		if (message == null || status.is5xxServerError()) {
			message = status.is5xxServerError()
					? "An unexpected error occurred"
					: "The request could not be completed";
		}
		return response(status, message);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiErrorResponse> handleValidationFailure(MethodArgumentNotValidException exception) {
		String details = exception.getBindingResult().getFieldErrors().stream()
				.map(this::validationMessage)
				.distinct()
				.collect(Collectors.joining("; "));
		String message = details.isEmpty() ? "Request validation failed"
				: "Request validation failed: " + details;
		return response(HttpStatus.BAD_REQUEST, message);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiErrorResponse> handleUnreadableRequest() {
		return response(HttpStatus.BAD_REQUEST, "Request body is missing or malformed");
	}

	@ExceptionHandler(TypeMismatchException.class)
	public ResponseEntity<ApiErrorResponse> handleTypeMismatch() {
		return response(HttpStatus.BAD_REQUEST, "Invalid path or query parameter");
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiErrorResponse> handleUnexpected(
			Exception exception,
			HttpServletRequest request) {
		if (exception instanceof ErrorResponse errorResponse) {
			HttpStatusCode status = errorResponse.getStatusCode();
			String message = errorResponse.getBody().getDetail();
			if (message == null || message.isBlank() || status.is5xxServerError()) {
				message = status.is5xxServerError()
						? "An unexpected error occurred"
						: "The request could not be completed";
			}
			if (status.is5xxServerError()) {
				logger.error("Unhandled exception while handling {}", request.getRequestURI(), exception);
			}
			return response(status, message);
		}
		logger.error("Unhandled exception while handling {}", request.getRequestURI(), exception);
		return response(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
	}

	private String validationMessage(FieldError error) {
		String message = error.getDefaultMessage();
		return error.getField() + ": " + (message == null ? "Invalid value" : message);
	}

	private ResponseEntity<ApiErrorResponse> response(HttpStatusCode status, String message) {
		return ResponseEntity.status(status)
				.body(new ApiErrorResponse(status.value(), message));
	}
}
