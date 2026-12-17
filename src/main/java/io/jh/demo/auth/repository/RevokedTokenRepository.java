package io.jh.demo.auth.repository;

import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;

import io.jh.demo.auth.entity.RevokedToken;

public interface RevokedTokenRepository extends JpaRepository<RevokedToken, String> {

	boolean existsByTokenId(String tokenId);

	void deleteByExpiresAtBefore(Instant instant);
}
