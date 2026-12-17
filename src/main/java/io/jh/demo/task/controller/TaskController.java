package io.jh.demo.task.controller;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.jh.demo.task.dto.AssignTaskRequest;
import io.jh.demo.task.dto.AssignableUserResponse;
import io.jh.demo.task.dto.CreateTaskRequest;
import io.jh.demo.task.dto.TaskResponse;
import io.jh.demo.task.dto.TaskSummaryResponse;
import io.jh.demo.task.dto.UpdateTaskRequest;
import io.jh.demo.task.dto.UpdateTaskStatusRequest;
import io.jh.demo.task.enums.TaskStatus;
import io.jh.demo.task.service.TaskService;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

	private final TaskService taskService;

	public TaskController(TaskService taskService) {
		this.taskService = taskService;
	}

	@PostMapping("/create")
	public ResponseEntity<TaskResponse> create(@Valid @RequestBody CreateTaskRequest request) {
		TaskResponse task = taskService.create(request);
		return ResponseEntity.created(URI.create("/api/tasks/view?taskId=" + task.id())).body(task);
	}

	@GetMapping("/list")
	public List<TaskSummaryResponse> list() {
		return taskService.listVisibleTo();
	}

	@GetMapping("/assignable-users")
	public List<AssignableUserResponse> listAssignableUsers() {
		return taskService.listAssignableUsers();
	}

	@GetMapping("/status-options")
	public List<TaskStatus> listStatusOptions() {
		return taskService.listStatusOptions();
	}

	@GetMapping("/view")
	public TaskResponse get(@RequestParam UUID taskId) {
		return taskService.getVisibleTask(taskId);
	}

	@PutMapping("/update")
	public TaskResponse update(
			@Valid @RequestBody UpdateTaskRequest request) {
		return taskService.update(request.taskId(), request);
	}

	@PutMapping("/assign")
	public TaskResponse assign(
			@Valid @RequestBody AssignTaskRequest request) {
		return taskService.assign(request.taskId(), request);
	}

	@PatchMapping("/update-status")
	public TaskResponse updateStatus(
			@Valid @RequestBody UpdateTaskStatusRequest request) {
		return taskService.updateStatus(request.taskId(), request);
	}

	@DeleteMapping("/{taskId}")
	public ResponseEntity<Void> delete(@PathVariable UUID taskId) {
		taskService.delete(taskId);
		return ResponseEntity.noContent().build();
	}
}
