package com.apexupi.ingress.repository;

import com.apexupi.ingress.model.IdempotencyKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface IdempotencyRepository extends JpaRepository<IdempotencyKey, Long> {
    boolean existsByTxnId(String txnId);

    Optional<IdempotencyKey> findByTxnId(String txnId);
}
