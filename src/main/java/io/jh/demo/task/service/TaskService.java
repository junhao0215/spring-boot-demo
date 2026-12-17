package io.jh.demo.task.service;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import io.jh.demo.security.CurrentUserService;
import io.jh.demo.task.dto.AssignTaskRequest;
import io.jh.demo.task.dto.AssignableUserResponse;
import io.jh.demo.task.dto.CreateTaskRequest;
import io.jh.demo.task.dto.TaskResponse;
import io.jh.demo.task.dto.TaskSummaryResponse;
import io.jh.demo.task.dto.UpdateTaskRequest;
import io.jh.demo.task.dto.UpdateTaskStatusRequest;
import io.jh.demo.task.entity.Task;
import io.jh.demo.task.enums.TaskStatus;
import io.jh.demo.task.repository.TaskRepository;
import io.jh.demo.user.UserAccount;
import io.jh.demo.user.UserAccountRepository;

@Service
public class TaskService {

	private final TaskRepository taskRepository;
	private final UserAccountRepository userAccountRepository;
	private final CurrentUserService currentUserService;

	public TaskService(
			TaskRepository taskRepository,
			UserAccountRepository userAccountRepository,
			CurrentUserService currentUserService) {
		this.taskRepository = taskRepository;
		this.userAccountRepository = userAccountRepository;
		this.currentUserService = currentUserService;
	}

	@Transactional
	public TaskResponse create(CreateTaskRequest request) {
		String currentUserId = currentUserService.currentUserId();
		UserAccount creator = userAccountRepository.findByUserId(currentUserId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.UNAUTHORIZED, "User account no longer exists"));
		return toResponse(taskRepository.save(new Task(
				request.title(), request.description(), TaskStatus.TODO, creator)));
	}

	@Transactional(readOnly = true)
	public List<TaskSummaryResponse> listVisibleTo() {
		String currentUserId = currentUserService.currentUserId();
		return taskRepository.findVisibleToUser(currentUserId).stream()
				.map(this::toSummary)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<AssignableUserResponse> listAssignableUsers() {
		return userAccountRepository.findAllUserIdsOrdered().stream()
				.map(AssignableUserResponse::new)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<TaskStatus> listStatusOptions() {
		return List.of(TaskStatus.values());
	}

	@Transactional(readOnly = true)
	public TaskResponse getVisibleTask(UUID taskId) {
		String currentUserId = currentUserService.currentUserId();
		return toResponse(taskRepository.findVisibleByIdAndUserId(taskId, currentUserId)
				.orElseThrow(() -> taskNotFound(taskId)));
	}

	@Transactional
	public TaskResponse update(UUID taskId, UpdateTaskRequest request) {
		String currentUserId = currentUserService.currentUserId();
		Task task = requireCreator(currentUserId, taskId);
		task.updateDetails(request.title(), request.description());
		return toResponse(task);
	}

	@Transactional
	public TaskResponse assign(UUID taskId, AssignTaskRequest request) {
		String currentUserId = currentUserService.currentUserId();
		Task task = requireCreator(currentUserId, taskId);
		if (task.getAssignee() != null) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT, "Task is already assigned and cannot be reassigned");
		}
		UserAccount assignee = userAccountRepository.findByUserId(request.assigneeUserId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Assignee not found"));
		task.assignTo(assignee);
		return toResponse(task);
	}

	@Transactional
	public TaskResponse updateStatus(
			UUID taskId,
			UpdateTaskStatusRequest request) {
		String currentUserId = currentUserService.currentUserId();
		Task task = taskRepository.findActiveByIdForUpdate(taskId)
				.orElseThrow(() -> taskNotFound(taskId));
		UserAccount assignee = task.getAssignee();
		boolean isAssignee = assignee != null && assignee.getUserId().equals(currentUserId);
		boolean isCreator = task.getCreator().getUserId().equals(currentUserId);
		if (!isCreator && !isAssignee) {
			throw taskNotFound(taskId);
		}
		if (assignee == null) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT, "Task must be assigned before its status can be updated");
		}
		if (!isAssignee) {
			throw new ResponseStatusException(
					HttpStatus.FORBIDDEN, "Only the assignee can update task status");
		}
		task.updateStatus(request.status());
		return toResponse(task);
	}

	@Transactional
	public void delete(UUID taskId) {
		String currentUserId = currentUserService.currentUserId();
		requireCreator(currentUserId, taskId).markDeleted();
	}

	private Task requireCreator(String currentUserId, UUID taskId) {
		return taskRepository.findActiveByIdAndCreatorUserId(taskId, currentUserId)
				.orElseGet(() -> {
					if (taskRepository.findVisibleByIdAndUserId(taskId, currentUserId).isPresent()) {
						throw new ResponseStatusException(
								HttpStatus.FORBIDDEN, "Only the task creator can perform this action");
					}
					throw taskNotFound(taskId);
				});
	}

	private ResponseStatusException taskNotFound(UUID taskId) {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found: " + taskId);
	}

	private TaskResponse toResponse(Task task) {
		return new TaskResponse(
				task.getId(),
				task.getTitle(),
				task.getDescription(),
				task.getStatus(),
				task.getCreator().getUserId(),
				task.getAssignee() == null ? null : task.getAssignee().getUserId(),
				task.getCreatedAt(),
				task.getUpdatedAt());
	}

	private TaskSummaryResponse toSummary(Task task) {
		return new TaskSummaryResponse(
				task.getId(),
				task.getTitle(),
				task.getDescription(),
				task.getStatus());
	}
}
