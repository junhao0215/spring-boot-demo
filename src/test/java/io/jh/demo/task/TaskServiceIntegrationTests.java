package io.jh.demo.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import io.jh.demo.main.DemoApplication;
import io.jh.demo.task.dto.AssignTaskRequest;
import io.jh.demo.task.dto.AssignableUserResponse;
import io.jh.demo.task.dto.CreateTaskRequest;
import io.jh.demo.task.dto.TaskResponse;
import io.jh.demo.task.dto.UpdateTaskRequest;
import io.jh.demo.task.dto.UpdateTaskStatusRequest;
import io.jh.demo.task.enums.TaskStatus;
import io.jh.demo.task.repository.TaskRepository;
import io.jh.demo.task.service.TaskService;
import io.jh.demo.user.UserAccount;
import io.jh.demo.user.UserAccountRepository;

@SpringBootTest(classes = DemoApplication.class)
@Transactional
class TaskServiceIntegrationTests {

	private final String creatorUserId = UUID.randomUUID().toString();
	private final String assigneeUserId = UUID.randomUUID().toString();
	private final String unrelatedUserId = UUID.randomUUID().toString();

	@Autowired
	private TaskService taskService;

	@Autowired
	private TaskRepository taskRepository;

	@Autowired
	private UserAccountRepository userAccountRepository;

	@BeforeEach
	void createUsers() {
		userAccountRepository.saveAll(List.of(
				new UserAccount(creatorUserId, "not-used"),
				new UserAccount(assigneeUserId, "not-used"),
				new UserAccount(unrelatedUserId, "not-used")));
		authenticateAs(creatorUserId);
	}

	@AfterEach
	void clearAuthentication() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void creatorCanCreateAssignUpdateAndDeleteWhileAssigneeCanViewAndUpdateStatus() {
		TaskResponse created = taskService.create(
				new CreateTaskRequest("Prepare release", "Release checklist"));

		assertEquals(TaskStatus.TODO, created.status());
		assertEquals(creatorUserId, created.createdByUserId());
		assertNotNull(created.createdAt());
		assertNotNull(created.updatedAt());
		assertEquals(1, taskService.listVisibleTo().size());
		assertEquals(created.id(), taskService.getVisibleTask(created.id()).id());

		TaskResponse assigned = taskService.assign(
				created.id(), new AssignTaskRequest(created.id(), assigneeUserId));
		assertEquals(assigneeUserId, assigned.assigneeUserId());

		authenticateAs(assigneeUserId);
		assertEquals(1, taskService.listVisibleTo().size());
		TaskResponse inProgress = taskService.updateStatus(
				created.id(), new UpdateTaskStatusRequest(created.id(), TaskStatus.IN_PROGRESS));
		assertEquals(TaskStatus.IN_PROGRESS, inProgress.status());

		authenticateAs(creatorUserId);
		ResponseStatusException creatorStatusDenied = assertThrows(
				ResponseStatusException.class,
				() -> taskService.updateStatus(
						created.id(), new UpdateTaskStatusRequest(created.id(), TaskStatus.COMPLETED)));
		assertEquals(HttpStatus.FORBIDDEN, creatorStatusDenied.getStatusCode());

		TaskResponse updated = taskService.update(
				created.id(),
				new UpdateTaskRequest(created.id(), "Release v1", "Ready to deploy"));
		assertEquals("Release v1", updated.title());
		assertEquals(TaskStatus.IN_PROGRESS, updated.status());

		taskService.delete(created.id());
		assertTrue(taskRepository.existsById(created.id()));
		assertTrue(taskRepository.findById(created.id()).orElseThrow().isDeleted());
		assertTrue(taskService.listVisibleTo().isEmpty());
		ResponseStatusException creatorNotFound = assertThrows(
				ResponseStatusException.class, () -> taskService.getVisibleTask(created.id()));
		assertEquals(HttpStatus.NOT_FOUND, creatorNotFound.getStatusCode());

		authenticateAs(assigneeUserId);
		assertTrue(taskService.listVisibleTo().isEmpty());
		ResponseStatusException assigneeNotFound = assertThrows(
				ResponseStatusException.class, () -> taskService.getVisibleTask(created.id()));
		assertEquals(HttpStatus.NOT_FOUND, assigneeNotFound.getStatusCode());

		authenticateAs(unrelatedUserId);
		assertTrue(taskService.listVisibleTo().isEmpty());
		ResponseStatusException unrelatedUserNotFound = assertThrows(
				ResponseStatusException.class, () -> taskService.getVisibleTask(created.id()));
		assertEquals(HttpStatus.NOT_FOUND, unrelatedUserNotFound.getStatusCode());
	}

	@Test
	void listsUserIdsAvailableForAssignment() {
		List<String> availableUserIds = taskService.listAssignableUsers().stream()
				.map(AssignableUserResponse::userId)
				.toList();

		assertTrue(availableUserIds.containsAll(List.of(creatorUserId, assigneeUserId, unrelatedUserId)));
	}

	@Test
	void listsAvailableTaskStatusOptions() {
		assertEquals(
				List.of(TaskStatus.TODO, TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED),
				taskService.listStatusOptions());
	}

	@Test
	void alreadyAssignedTaskCannotBeAssignedAgain() {
		TaskResponse created = taskService.create(
				new CreateTaskRequest("Prepare release", null));
		taskService.assign(created.id(), new AssignTaskRequest(created.id(), assigneeUserId));

		ResponseStatusException conflict = assertThrows(ResponseStatusException.class,
				() -> taskService.assign(
						created.id(), new AssignTaskRequest(created.id(), unrelatedUserId)));

		assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());
		assertEquals(assigneeUserId, taskService.getVisibleTask(created.id()).assigneeUserId());
	}

	@Test
	void assigneeCannotEditTaskDetails() {
		TaskResponse created = taskService.create(
				new CreateTaskRequest("Prepare release", null));
		taskService.assign(created.id(), new AssignTaskRequest(created.id(), assigneeUserId));
		authenticateAs(assigneeUserId);

		ResponseStatusException denied = assertThrows(ResponseStatusException.class,
				() -> taskService.update(created.id(),
						new UpdateTaskRequest(created.id(), "Changed", "Not allowed")));
		assertEquals(HttpStatus.FORBIDDEN, denied.getStatusCode());
	}

	@Test
	void creatorCannotUpdateStatusBeforeTaskIsAssigned() {
		TaskResponse created = taskService.create(
				new CreateTaskRequest("Unassigned task", null));

		ResponseStatusException conflict = assertThrows(ResponseStatusException.class,
				() -> taskService.updateStatus(
						created.id(), new UpdateTaskStatusRequest(created.id(), TaskStatus.IN_PROGRESS)));

		assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());
		assertEquals(TaskStatus.TODO, taskService.getVisibleTask(created.id()).status());
	}

	@Test
	void onlyCreatorCanDeleteTask() {
		TaskResponse created = taskService.create(
				new CreateTaskRequest("Creator-owned task", null));
		taskService.assign(created.id(), new AssignTaskRequest(created.id(), assigneeUserId));
		authenticateAs(assigneeUserId);

		ResponseStatusException denied = assertThrows(
				ResponseStatusException.class, () -> taskService.delete(created.id()));

		assertEquals(HttpStatus.FORBIDDEN, denied.getStatusCode());
		assertFalse(taskRepository.findById(created.id()).orElseThrow().isDeleted());
	}

	@Test
	void tasksAreHiddenFromUnrelatedUsers() {
		TaskResponse created = taskService.create(
				new CreateTaskRequest("Private task", null));

		authenticateAs(unrelatedUserId);
		assertTrue(taskService.listVisibleTo().isEmpty());
		ResponseStatusException notFound = assertThrows(ResponseStatusException.class,
				() -> taskService.getVisibleTask(created.id()));
		assertEquals(HttpStatus.NOT_FOUND, notFound.getStatusCode());
	}

	private void authenticateAs(String userId) {
		Instant now = Instant.now();
		Jwt jwt = Jwt.withTokenValue("test-token")
				.header("alg", "HS256")
				.subject(userId)
				.issuedAt(now)
				.expiresAt(now.plusSeconds(60))
				.build();
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(new JwtAuthenticationToken(jwt));
		SecurityContextHolder.setContext(context);
	}
}
