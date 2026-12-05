package edu.wsu.capstone.app.ledger;

import jakarta.persistence.*;

@Entity
@Table(name = "accounts")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "account_id")
    private Integer accountId;

    @Column(name = "account_type_id", nullable = false)
    private Integer accountTypeId;

    @Column(name = "entity_id", nullable = false)
    private Integer entityId;

    @Column(nullable = false)
    private String name;

    protected Account() {}

    public Integer getAccountId() {
        return accountId;
    }

    public Integer getAccountTypeId() {
        return accountTypeId;
    }

    public Integer getEntityId() {
        return entityId;
    }

    public String getName() {
        return name;
    }
}