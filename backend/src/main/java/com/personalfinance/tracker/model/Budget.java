package com.personalfinance.tracker.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * MongoDB document representing a user-owned monthly category budget.
 */
@Document(collection = "budgets")
@CompoundIndex(
        name = "user_category_month_year_unique_idx",
        def = "{'userId': 1, 'normalizedCategory': 1, 'month': 1, 'year': 1}",
        unique = true
)
public class Budget {

    @Id
    private String id;

    @Indexed
    private String userId;

    private String category;
    private String normalizedCategory;
    private BigDecimal monthlyLimit;
    private Integer month;
    private Integer year;
    private Instant createdAt;
    private Instant updatedAt;

    public Budget() {
    }

    public Budget(
            String userId,
            String category,
            BigDecimal monthlyLimit,
            Integer month,
            Integer year,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.userId = userId;
        this.category = trimCategory(category);
        this.normalizedCategory = normalizeCategoryKey(category);
        this.monthlyLimit = monthlyLimit;
        this.month = month;
        this.year = year;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static String trimCategory(String category) {
        return category != null ? category.trim() : null;
    }

    public static String normalizeCategoryKey(String category) {
        return category != null ? category.trim().toLowerCase(Locale.ROOT) : null;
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

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = trimCategory(category);
        this.normalizedCategory = normalizeCategoryKey(category);
    }

    public String getNormalizedCategory() {
        return normalizedCategory;
    }

    public void setNormalizedCategory(String normalizedCategory) {
        this.normalizedCategory = normalizeCategoryKey(normalizedCategory);
    }

    public BigDecimal getMonthlyLimit() {
        return monthlyLimit;
    }

    public void setMonthlyLimit(BigDecimal monthlyLimit) {
        this.monthlyLimit = monthlyLimit;
    }

    public Integer getMonth() {
        return month;
    }

    public void setMonth(Integer month) {
        this.month = month;
    }

    public Integer getYear() {
        return year;
    }

    public void setYear(Integer year) {
        this.year = year;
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
