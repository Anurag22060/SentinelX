package com.sentinelx.repository;

import com.sentinelx.entity.Account;
import com.sentinelx.entity.AccountStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface AccountRepository extends JpaRepository<Account, Long>, JpaSpecificationExecutor<Account> {
    Optional<Account> findByAccountNumber(String accountNumber);

    /** Row lock that serialises all money movement and fraud evaluation per account. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.accountNumber = :number")
    Optional<Account> lockByAccountNumber(@Param("number") String number);

    long countByRiskScoreGreaterThanEqualAndStatusNot(int score, AccountStatus status);
}
