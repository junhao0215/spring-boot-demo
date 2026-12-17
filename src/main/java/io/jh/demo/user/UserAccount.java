package io.jh.demo.user;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "app_user")
public class UserAccount {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "user_id", nullable = false, unique = true, length = 100)
	private String userId;

	@Column(name = "password_hash", nullable = false, length = 100)
	private String passwordHash;

	public UserAccount(String userId, String passwordHash) {
		this.userId = userId;
		this.passwordHash = passwordHash;
	}

	protected UserAccount() {
	}

	public UUID getId() {
		return id;
	}

	public String getUserId() {
		return userId;
	}

	public String getPasswordHash() {
		return passwordHash;
	}
}
