package io.jh.demo.auth.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "revoked_token", indexes = @Index(name = "idx_revoked_token_expires_at", columnList = "expires_at"))
public class RevokedToken {

	@Id
	@Column(length = 36)
	private String tokenId;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	protected RevokedToken() {
	}

	public RevokedToken(String tokenId, Instant expiresAt) {
		this.tokenId = tokenId;
		this.expiresAt = expiresAt;
	}
}
