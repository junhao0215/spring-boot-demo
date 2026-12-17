package io.jh.demo.task.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateTaskRequest(
		@NotNull UUID taskId,
		@NotBlank @Size(max = 200) String title,
		@Size(max = 5000) String description) {
}
