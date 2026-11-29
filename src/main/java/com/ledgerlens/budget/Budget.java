package com.ledgerlens.budget;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ledgerlens.transaction.Category;
import com.ledgerlens.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

// one spending limit per user, category and month, month stored like "2026-11"
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = { "owner_id", "category", "budget_month" }))
public class Budget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User owner;

    @Enumerated(EnumType.STRING)
    private Category category;

    @Column(name = "budget_month", length = 7)
    private String month;

    @Column(name = "limit_amount", precision = 12, scale = 2)
    private BigDecimal limit;

    protected Budget() {
    }

    public Budget(User owner, Category category, String month, BigDecimal limit) {
        this.owner = owner;
        this.category = category;
        this.month = month;
        this.limit = limit;
    }

    public Long getId() {
        return id;
    }

    public Category getCategory() {
        return category;
    }

    public String getMonth() {
        return month;
    }

    public BigDecimal getLimit() {
        return limit;
    }

    public void setLimit(BigDecimal limit) {
        this.limit = limit;
    }
}
