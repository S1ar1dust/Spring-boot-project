package edu.wsu.capstone.app.ledger;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository
        extends JpaRepository<Account, Integer> {

    List<Account> findByEntityId(Integer entityId);
}