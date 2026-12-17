package io.jh.demo.task.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import io.jh.demo.task.entity.Task;

public interface TaskRepository extends JpaRepository<Task, UUID> {

	@Query("""
			select task from Task task
			left join task.assignee assignee
			where task.deleted = false
				and (task.creator.userId = :userId or assignee.userId = :userId)
			order by task.createdAt desc
			""")
	List<Task> findVisibleToUser(@Param("userId") String userId);

	@Query("""
			select task from Task task
			left join task.assignee assignee
			where task.id = :taskId
				and task.deleted = false
				and (task.creator.userId = :userId or assignee.userId = :userId)
			""")
	Optional<Task> findVisibleByIdAndUserId(
			@Param("taskId") UUID taskId,
			@Param("userId") String userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select task from Task task
			where task.id = :taskId
				and task.creator.userId = :userId
				and task.deleted = false
			""")
	Optional<Task> findActiveByIdAndCreatorUserId(
			@Param("taskId") UUID taskId,
			@Param("userId") String userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select task from Task task
			where task.id = :taskId
				and task.deleted = false
			""")
	Optional<Task> findActiveByIdForUpdate(@Param("taskId") UUID taskId);
}
