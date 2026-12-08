package kz.iitu.expenses.model;

import java.math.BigDecimal;
import java.time.LocalDate;

// JSON body of POST and PUT /api/expenses.
// It has no id (the database generates ids) and it refers to the category by its id.
public record ExpenseRequest(String description, BigDecimal amount, LocalDate date, Long categoryId) {
}
