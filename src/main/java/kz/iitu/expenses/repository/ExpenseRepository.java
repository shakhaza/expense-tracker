package kz.iitu.expenses.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import kz.iitu.expenses.model.Expense;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    // Is there at least one expense that belongs to this category?
    boolean existsByCategoryId(Long categoryId);
}
