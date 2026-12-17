package io.jh.demo.auth.controller;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import io.jh.demo.auth.dto.LoginRequest;
import io.jh.demo.auth.dto.LoginResponse;
import io.jh.demo.auth.dto.RefreshRequest;
import io.jh.demo.auth.dto.RefreshResponse;
import io.jh.demo.auth.service.JwtTokenService;
import io.jh.demo.security.CurrentUserService;
import io.jh.demo.user.UserAccount;
import io.jh.demo.user.UserAccountRepository;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthenticationManager authenticationManager;
	private final UserAccountRepository userAccountRepository;
	private final JwtTokenService jwtTokenService;
	private final CurrentUserService currentUserService;

	public AuthController(
			AuthenticationManager authenticationManager,
			UserAccountRepository userAccountRepository,
			JwtTokenService jwtTokenService,
			CurrentUserService currentUserService) {
		this.authenticationManager = authenticationManager;
		this.userAccountRepository = userAccountRepository;
		this.jwtTokenService = jwtTokenService;
		this.currentUserService = currentUserService;
	}

	@PostMapping("/login")
	public LoginResponse login(@Valid @RequestBody LoginRequest request) {
		if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password exceeds 72 UTF-8 bytes");
		}
		String userId = request.userId();
		Authentication authentication = authenticationManager.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(userId, request.password()));
		UserAccount user = userAccountRepository.findByUserId(authentication.getName())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
		JwtTokenService.IssuedTokens tokens = jwtTokenService.issue(user);
		return new LoginResponse(
				tokens.accessToken(),
				"Bearer",
				tokens.accessTokenExpiresAt(),
				tokens.refreshToken(),
				tokens.refreshTokenExpiresAt());
	}

	@PostMapping("/refresh")
	public RefreshResponse refresh(@Valid @RequestBody RefreshRequest request) {
		JwtTokenService.IssuedToken token = jwtTokenService.refresh(request.refreshToken());
		return new RefreshResponse(token.value(), "Bearer", token.expiresAt());
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout() {
		jwtTokenService.revoke(currentUserService.currentJwt());
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/me")
	public Map<String, String> currentUser() {
		return Map.of("userId", currentUserService.currentUserId());
	}
}
