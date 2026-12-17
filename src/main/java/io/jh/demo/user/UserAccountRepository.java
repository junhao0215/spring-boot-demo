package io.jh.demo.user;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {

	Optional<UserAccount> findByUserId(String userId);

	@Query("select account.userId from UserAccount account order by account.userId")
	List<String> findAllUserIdsOrdered();

	void deleteByUserId(String userId);
}
