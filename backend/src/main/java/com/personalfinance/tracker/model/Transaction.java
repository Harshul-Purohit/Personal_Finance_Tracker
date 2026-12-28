package com.personalfinance.tracker.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * MongoDB document representing a user-owned income or expense transaction.
 */
@Document(collection = "transactions")
@CompoundIndex(name = "user_date_idx", def = "{'userId': 1, 'date': -1}")
public class Transaction {

    @Id
    private String id;

    @Indexed
    private String userId;

    private TransactionType type;
    private BigDecimal amount;
    private String category;
    private String note;
    private LocalDate date;
    private Instant createdAt;
    private Instant updatedAt;

    public Transaction() {
    }

    public Transaction(
            String userId,
            TransactionType type,
            BigDecimal amount,
            String category,
            String note,
            LocalDate date,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.userId = userId;
        this.type = type;
        this.amount = amount;
        this.category = normalizeCategory(category);
        this.note = normalizeNote(note);
        this.date = date;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static String normalizeCategory(String category) {
        return category != null ? category.trim() : null;
    }

    public static String normalizeNote(String note) {
        if (note == null) {
            return null;
        }
        String trimmed = note.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public TransactionType getType() {
        return type;
    }

    public void setType(TransactionType type) {
        this.type = type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = normalizeCategory(category);
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = normalizeNote(note);
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
