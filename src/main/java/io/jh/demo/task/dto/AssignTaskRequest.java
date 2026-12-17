package io.jh.demo.task.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AssignTaskRequest(
		@NotNull UUID taskId,
		@NotBlank @Size(max = 100) String assigneeUserId) {
}
