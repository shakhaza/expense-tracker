package kz.iitu.expenses.model;

import java.math.BigDecimal;

// One row of the summary: a category name and the total amount spent in it
public record CategoryTotal(String category, BigDecimal total) {
}
