package io.jh.demo.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

import io.jh.demo.auth.controller.AuthController;
import io.jh.demo.auth.dto.LoginRequest;
import io.jh.demo.auth.dto.LoginResponse;
import io.jh.demo.auth.dto.RefreshRequest;
import io.jh.demo.auth.dto.RefreshResponse;
import io.jh.demo.auth.repository.RevokedTokenRepository;
import io.jh.demo.main.DemoApplication;
import io.jh.demo.user.UserAccount;
import io.jh.demo.user.UserAccountRepository;

@SpringBootTest(classes = DemoApplication.class)
class AuthIntegrationTests {

	private final String userId = UUID.randomUUID().toString();
	private final String password = "local-test-password";
	private final List<String> revokedTokenIds = new ArrayList<>();

	@Autowired
	private AuthController authController;

	@Autowired
	private AuthenticationManager authenticationManager;

	@Autowired
	private JwtDecoder jwtDecoder;

	@Autowired
	@Qualifier("refreshJwtDecoder")
	private JwtDecoder refreshJwtDecoder;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private UserAccountRepository userAccountRepository;

	@Autowired
	private RevokedTokenRepository revokedTokenRepository;

	@BeforeEach
	void createUser() {
		userAccountRepository.save(new UserAccount(userId, passwordEncoder.encode(password)));
	}

	@AfterEach
	void removeTestData() {
		SecurityContextHolder.clearContext();
		revokedTokenIds.forEach(revokedTokenRepository::deleteById);
		userAccountRepository.deleteByUserId(userId);
	}

	@Test
	void loginTokenAuthenticatesAndLogoutRevokesIt() {
		LoginResponse response = authController.login(new LoginRequest(userId, password));
		Jwt jwt = jwtDecoder.decode(response.accessToken());
		Jwt refreshJwt = refreshJwtDecoder.decode(response.refreshToken());
		revokedTokenIds.add(jwt.getId());
		revokedTokenIds.add(jwt.getClaimAsString("sid"));

		assertEquals(userId, jwt.getSubject());
		assertEquals("access", jwt.getClaimAsString("token_type"));
		assertEquals("refresh", refreshJwt.getClaimAsString("token_type"));
		assertEquals(response.refreshTokenExpiresAt(), refreshJwt.getExpiresAt());
		assertEquals("Bearer", response.tokenType());
		assertTrue(jwt.getExpiresAt().isAfter(Instant.now().plusSeconds(290)));
		assertTrue(jwt.getExpiresAt().isBefore(Instant.now().plus(Duration.ofMinutes(5))));
		assertTrue(refreshJwt.getExpiresAt().isAfter(Instant.now().plusSeconds(890)));
		assertTrue(refreshJwt.getExpiresAt().isBefore(Instant.now().plus(Duration.ofMinutes(15))));

		SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
		authController.logout();

		assertThrows(JwtException.class, () -> jwtDecoder.decode(response.accessToken()));
		assertThrows(JwtException.class, () -> refreshJwtDecoder.decode(response.refreshToken()));
	}

	@Test
	void refreshIssuesAnAccessTokenWithinTheOriginalSessionLimit() {
		LoginResponse login = authController.login(new LoginRequest(userId, password));
		Jwt originalRefreshToken = refreshJwtDecoder.decode(login.refreshToken());

		RefreshResponse refreshed = authController.refresh(new RefreshRequest(login.refreshToken()));
		Jwt accessToken = jwtDecoder.decode(refreshed.accessToken());

		assertEquals(userId, accessToken.getSubject());
		assertEquals(originalRefreshToken.getId(), accessToken.getClaimAsString("sid"));
		assertEquals(login.refreshTokenExpiresAt().getEpochSecond(),
				((Number) accessToken.getClaim("session_exp")).longValue());
		assertTrue(accessToken.getExpiresAt().isAfter(Instant.now().plusSeconds(290)));
		assertFalse(accessToken.getExpiresAt().isAfter(originalRefreshToken.getExpiresAt()));
	}

	@Test
	void refreshRejectsAnAccessToken() {
		LoginResponse login = authController.login(new LoginRequest(userId, password));

		assertThrows(ResponseStatusException.class,
				() -> authController.refresh(new RefreshRequest(login.accessToken())));
	}

	@Test
	void liquibaseSeededUsersCanLoginWithTheirPasswords() {
		assertEquals("Bearer", authController.login(new LoginRequest("user1", "password123")).tokenType());
		assertEquals("Bearer", authController.login(new LoginRequest("user2", "password456")).tokenType());
	}

	@Test
	void loginRejectsIncorrectPassword() {
		assertThrows(BadCredentialsException.class, () -> authenticationManager.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(userId, "incorrect-password")));
	}

	@Test
	void loginRejectsPasswordsOverBcryptByteLimit() {
		assertThrows(ResponseStatusException.class,
				() -> authController.login(new LoginRequest(userId, "\u00e9".repeat(37))));
	}
}
