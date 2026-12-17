package io.jh.demo.auth.service;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import io.jh.demo.auth.entity.RevokedToken;
import io.jh.demo.auth.repository.RevokedTokenRepository;
import io.jh.demo.user.UserAccount;

@Service
public class JwtTokenService {

	private final JwtEncoder jwtEncoder;
	private final JwtDecoder refreshJwtDecoder;
	private final RevokedTokenRepository revokedTokenRepository;
	private final Duration accessTokenTtl;
	private final Duration refreshTokenTtl;

	public JwtTokenService(
			JwtEncoder jwtEncoder,
			@Qualifier("refreshJwtDecoder") JwtDecoder refreshJwtDecoder,
			RevokedTokenRepository revokedTokenRepository,
			@Value("${app.jwt.access-token-ttl}") Duration accessTokenTtl,
			@Value("${app.jwt.refresh-token-ttl}") Duration refreshTokenTtl) {
		this.jwtEncoder = jwtEncoder;
		this.refreshJwtDecoder = refreshJwtDecoder;
		this.revokedTokenRepository = revokedTokenRepository;
		this.accessTokenTtl = accessTokenTtl;
		this.refreshTokenTtl = refreshTokenTtl;
	}

	public IssuedTokens issue(UserAccount user) {
		Instant issuedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
		String sessionId = UUID.randomUUID().toString();
		Instant refreshExpiresAt = issuedAt.plus(refreshTokenTtl);
		IssuedToken accessToken = issueAccessToken(
				user.getUserId(), sessionId, issuedAt, refreshExpiresAt);
		JwtClaimsSet refreshClaims = JwtClaimsSet.builder()
			.subject(user.getUserId())
			.issuedAt(issuedAt)
			.expiresAt(refreshExpiresAt)
			.id(sessionId)
			.claim("token_type", "refresh")
			.build();
		Jwt refreshJwt = jwtEncoder.encode(JwtEncoderParameters.from(
				JwsHeader.with(MacAlgorithm.HS256).build(), refreshClaims));
		return new IssuedTokens(
				accessToken.value(),
				accessToken.expiresAt(),
				refreshJwt.getTokenValue(),
				refreshExpiresAt);
	}

	public IssuedToken refresh(String refreshToken) {
		Jwt refreshJwt;
		try {
			refreshJwt = refreshJwtDecoder.decode(refreshToken);
		} catch (JwtException exception) {
			throw new ResponseStatusException(
					HttpStatus.UNAUTHORIZED, "Refresh token is invalid or expired", exception);
		}
		return issueAccessToken(
				refreshJwt.getSubject(),
				refreshJwt.getId(),
				Instant.now(),
				refreshJwt.getExpiresAt());
	}

	@Transactional
	public void revoke(Jwt jwt) {
		String tokenId = jwt.getId();
		Instant expiresAt = jwt.getExpiresAt();
		String sessionId = jwt.getClaimAsString("sid");
		Object sessionExpirationClaim = jwt.getClaim("session_exp");
		if (tokenId == null || expiresAt == null || sessionId == null
				|| !(sessionExpirationClaim instanceof Number sessionExpirationSeconds)) {
			throw new IllegalArgumentException("Access JWT must include session and expiration claims");
		}
		Instant sessionExpiresAt = Instant.ofEpochSecond(sessionExpirationSeconds.longValue());
		revokedTokenRepository.deleteByExpiresAtBefore(Instant.now());
		revokeTokenId(tokenId, expiresAt);
		revokeTokenId(sessionId, sessionExpiresAt);
	}

	private IssuedToken issueAccessToken(
			String userId,
			String sessionId,
			Instant issuedAt,
			Instant sessionExpiresAt) {
		issuedAt = issuedAt.truncatedTo(ChronoUnit.SECONDS);
		if (!sessionExpiresAt.isAfter(issuedAt)) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh session has expired");
		}
		Instant expiresAt = issuedAt.plus(accessTokenTtl);
		if (expiresAt.isAfter(sessionExpiresAt)) {
			expiresAt = sessionExpiresAt;
		}
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.subject(userId)
				.issuedAt(issuedAt)
				.expiresAt(expiresAt)
				.id(UUID.randomUUID().toString())
				.claim("token_type", "access")
				.claim("sid", sessionId)
				.claim("session_exp", sessionExpiresAt.getEpochSecond())
				.build();
		Jwt jwt = jwtEncoder.encode(JwtEncoderParameters.from(
				JwsHeader.with(MacAlgorithm.HS256).build(), claims));
		return new IssuedToken(jwt.getTokenValue(), expiresAt);
	}

	private void revokeTokenId(String tokenId, Instant expiresAt) {
		if (!revokedTokenRepository.existsById(tokenId)) {
			revokedTokenRepository.save(new RevokedToken(tokenId, expiresAt));
		}
	}

	public record IssuedToken(String value, Instant expiresAt) {
	}

	public record IssuedTokens(
			String accessToken,
			Instant accessTokenExpiresAt,
			String refreshToken,
			Instant refreshTokenExpiresAt) {
	}
}
