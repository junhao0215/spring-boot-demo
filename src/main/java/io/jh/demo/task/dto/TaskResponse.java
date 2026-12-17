package io.jh.demo.task.dto;

import java.time.Instant;
import java.util.UUID;

import io.jh.demo.task.enums.TaskStatus;

public record TaskResponse(
		UUID id,
		String title,
		String description,
		TaskStatus status,
		String createdByUserId,
		String assigneeUserId,
		Instant createdAt,
		Instant updatedAt) {
}
