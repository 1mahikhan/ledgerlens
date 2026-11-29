package com.ledgerlens.account;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ledgerlens.user.User;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User owner;

    private String name;

    @Enumerated(EnumType.STRING)
    private AccountType type;

    private Instant createdAt = Instant.now();

    protected Account() {
    }

    public Account(User owner, String name, AccountType type) {
        this.owner = owner;
        this.name = name;
        this.type = type;
    }

    public Long getId() {
        return id;
    }

    public User getOwner() {
        return owner;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public AccountType getType() {
        return type;
    }

    public void setType(AccountType type) {
        this.type = type;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
