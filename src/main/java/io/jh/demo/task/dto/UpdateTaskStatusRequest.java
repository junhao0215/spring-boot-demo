package io.jh.demo.task.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

import io.jh.demo.task.enums.TaskStatus;

public record UpdateTaskStatusRequest(
		@NotNull UUID taskId,
		@NotNull TaskStatus status) {
}
