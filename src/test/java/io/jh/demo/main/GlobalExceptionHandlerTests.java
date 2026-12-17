package io.jh.demo.main;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

class GlobalExceptionHandlerTests {

	private final GlobalExceptionHandler exceptionHandler = new GlobalExceptionHandler();

	@Test
	void unexpectedErrorsReturnGenericServerErrorWithoutLeakingExceptionMessage() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setRequestURI("/api/test");

		ApiErrorResponse response = exceptionHandler.handleUnexpected(
				new IllegalStateException("database password must not be exposed"), request).getBody();

		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR.value(), response.errorCode());
		assertEquals("An unexpected error occurred", response.errorMsg());
	}

	@Test
	void authenticationErrorsReturnClientSafeMessage() {
		ApiErrorResponse response = exceptionHandler.handleAuthenticationFailure().getBody();

		assertEquals(HttpStatus.UNAUTHORIZED.value(), response.errorCode());
		assertEquals("Invalid user ID or password", response.errorMsg());
	}

	@Test
	void statusExceptionsReturnHttpStatusAndReason() {
		ApiErrorResponse response = exceptionHandler.handleResponseStatus(
				new ResponseStatusException(HttpStatus.CONFLICT, "Task is already assigned"))
				.getBody();

		assertEquals(HttpStatus.CONFLICT.value(), response.errorCode());
		assertEquals("Task is already assigned", response.errorMsg());
	}
}
