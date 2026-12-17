package io.jh.demo.task.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTaskRequest(
		@NotBlank @Size(max = 200) String title,
		@Size(max = 5000) String description) {
}
