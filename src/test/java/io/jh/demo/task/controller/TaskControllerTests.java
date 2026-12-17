package io.jh.demo.task.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import io.jh.demo.main.ApplicationTimezoneConfiguration;
import io.jh.demo.task.dto.TaskResponse;
import io.jh.demo.task.dto.TaskSummaryResponse;
import io.jh.demo.task.enums.TaskStatus;
import io.jh.demo.task.service.TaskService;
import tools.jackson.databind.json.JsonMapper;

class TaskControllerTests {

	private final TaskService taskService = mock(TaskService.class);
	private final MockMvc mockMvc = MockMvcBuilders
			.standaloneSetup(new TaskController(taskService))
			.setMessageConverters(new JacksonJsonHttpMessageConverter(
					JsonMapper.builder()
							.addModule(new ApplicationTimezoneConfiguration().instantTimezoneModule())
							.build()))
			.build();

	@Test
	void listReturnsOnlyTaskSummaryFields() throws Exception {
		UUID taskId = UUID.randomUUID();
		when(taskService.listVisibleTo()).thenReturn(List.of(
				new TaskSummaryResponse(taskId, "Prepare release", "Release checklist", TaskStatus.TODO)));

		mockMvc.perform(get("/api/tasks/list"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$[0].id").value(taskId.toString()))
				.andExpect(jsonPath("$[0].title").value("Prepare release"))
				.andExpect(jsonPath("$[0].description").value("Release checklist"))
				.andExpect(jsonPath("$[0].status").value("TODO"))
				.andExpect(jsonPath("$[0].createdByUserId").doesNotExist())
				.andExpect(jsonPath("$[0].assigneeUserId").doesNotExist())
				.andExpect(jsonPath("$[0].createdAt").doesNotExist())
				.andExpect(jsonPath("$[0].updatedAt").doesNotExist());
	}

	@Test
	void viewReturnsFullTaskDetails() throws Exception {
		UUID taskId = UUID.randomUUID();
		Instant createdAt = Instant.parse("2026-01-01T10:00:00Z");
		Instant updatedAt = Instant.parse("2026-01-02T10:00:00Z");
		when(taskService.getVisibleTask(taskId)).thenReturn(new TaskResponse(
				taskId,
				"Prepare release",
				"Release checklist",
				TaskStatus.IN_PROGRESS,
				"creator",
				"assignee",
				createdAt,
				updatedAt));

		mockMvc.perform(get("/api/tasks/view").param("taskId", taskId.toString()))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.id").value(taskId.toString()))
				.andExpect(jsonPath("$.createdByUserId").value("creator"))
				.andExpect(jsonPath("$.assigneeUserId").value("assignee"))
				.andExpect(jsonPath("$.createdAt").value("2026-01-01T18:00:00+08:00"))
				.andExpect(jsonPath("$.updatedAt").value("2026-01-02T18:00:00+08:00"));
	}
}
