package io.jh.demo.task.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import io.jh.demo.task.enums.TaskStatus;
import io.jh.demo.user.UserAccount;

@Entity
@Table(name = "task", indexes = {
		@Index(name = "idx_task_creator", columnList = "created_by_user_id"),
		@Index(name = "idx_task_assignee", columnList = "assignee_user_id")
})
public class Task {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false, length = 200)
	private String title;

	@Column(length = 5000)
	private String description;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private TaskStatus status;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "created_by_user_id", referencedColumnName = "user_id", nullable = false,
			foreignKey = @ForeignKey(name = "fk_task_creator"))
	private UserAccount creator;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "assignee_user_id", referencedColumnName = "user_id",
			foreignKey = @ForeignKey(name = "fk_task_assignee"))
	private UserAccount assignee;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Column(nullable = false)
	private boolean deleted;

	protected Task() {
	}

	public Task(String title, String description, TaskStatus status, UserAccount creator) {
		this.title = title;
		this.description = description;
		this.status = status;
		this.creator = creator;
	}

	public void updateDetails(String title, String description) {
		this.title = title;
		this.description = description;
		touch();
	}

	public void assignTo(UserAccount assignee) {
		this.assignee = assignee;
		touch();
	}

	public void updateStatus(TaskStatus status) {
		this.status = status;
		touch();
	}

	public void markDeleted() {
		deleted = true;
		touch();
	}

	@PrePersist
	void initializeTimestamps() {
		Instant now = Instant.now();
		createdAt = now;
		updatedAt = now;
	}

	@PreUpdate
	void updateTimestamp() {
		touch();
	}

	private void touch() {
		updatedAt = Instant.now();
	}

	public UUID getId() {
		return id;
	}

	public String getTitle() {
		return title;
	}

	public String getDescription() {
		return description;
	}

	public TaskStatus getStatus() {
		return status;
	}

	public UserAccount getCreator() {
		return creator;
	}

	public UserAccount getAssignee() {
		return assignee;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public boolean isDeleted() {
		return deleted;
	}
}
