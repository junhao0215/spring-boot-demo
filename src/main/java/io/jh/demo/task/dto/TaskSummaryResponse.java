package io.jh.demo.task.dto;

import java.util.UUID;

import io.jh.demo.task.enums.TaskStatus;

public record TaskSummaryResponse(
		UUID id,
		String title,
		String description,
		TaskStatus status) {
}
