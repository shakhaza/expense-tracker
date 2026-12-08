package kz.iitu.expenses.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import kz.iitu.expenses.model.Category;
import kz.iitu.expenses.model.CategoryTotal;
import kz.iitu.expenses.model.Expense;
import kz.iitu.expenses.model.ExpenseRequest;
import kz.iitu.expenses.repository.CategoryRepository;
import kz.iitu.expenses.repository.ExpenseRepository;

@Service
public class ExpenseService {

    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000000");

    private final ExpenseRepository expenseRepository;
    private final CategoryRepository categoryRepository;

    // Constructor injection: Spring passes the repositories here
    public ExpenseService(ExpenseRepository expenseRepository, CategoryRepository categoryRepository) {
        this.expenseRepository = expenseRepository;
        this.categoryRepository = categoryRepository;
    }

    // The newest expenses come first
    public List<Expense> getAll() {
        return expenseRepository.findAll(Sort.by(Sort.Direction.DESC, "date", "id"));
    }

    // Returns null if there is no expense with this id
    public Expense getById(Long id) {
        return expenseRepository.findById(id).orElse(null);
    }

    // Server-side validation. Returns an error message, or null if the data is valid.
    public String validate(ExpenseRequest request) {
        if (request.description() == null || request.description().isBlank()) {
            return "Description must not be blank";
        }
        if (request.description().trim().length() > 100) {
            return "Description must be at most 100 characters";
        }
        if (request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            return "Amount must be greater than 0";
        }
        if (request.amount().compareTo(MAX_AMOUNT) > 0) {
            return "Amount must not be greater than " + MAX_AMOUNT;
        }
        if (request.amount().scale() > 2) {
            return "Amount can have at most 2 decimal places";
        }
        if (request.date() == null) {
            return "Date is required";
        }
        if (request.categoryId() == null || !categoryRepository.existsById(request.categoryId())) {
            return "Category does not exist";
        }
        return null;
    }

    public Expense create(ExpenseRequest request) {
        Expense expense = new Expense();
        copyFields(request, expense);
        return expenseRepository.save(expense); // the database generates the id
    }

    // Returns null if there is no expense with this id
    public Expense update(Long id, ExpenseRequest request) {
        Expense expense = getById(id);
        if (expense == null) {
            return null;
        }
        copyFields(request, expense);
        return expenseRepository.save(expense);
    }

    // Returns false if there is no expense with this id
    public boolean delete(Long id) {
        Expense expense = getById(id);
        if (expense == null) {
            return false;
        }
        expenseRepository.delete(expense);
        return true;
    }

    // Data processing: adds up the amounts of all expenses for each category
    public List<CategoryTotal> getTotalsByCategory() {
        Map<String, BigDecimal> totals = new TreeMap<>();
        for (Expense expense : expenseRepository.findAll()) {
            String name = expense.getCategory().getName();
            BigDecimal current = totals.getOrDefault(name, BigDecimal.ZERO);
            totals.put(name, current.add(expense.getAmount()));
        }

        List<CategoryTotal> result = new ArrayList<>();
        for (String name : totals.keySet()) {
            result.add(new CategoryTotal(name, totals.get(name)));
        }
        // The category with the largest total comes first
        result.sort((a, b) -> b.total().compareTo(a.total()));
        return result;
    }

    // Copies the values from the request into the entity. The id is never changed.
    private void copyFields(ExpenseRequest request, Expense expense) {
        // validate() has already checked that the category exists
        Category category = categoryRepository.findById(request.categoryId()).orElse(null);

        expense.setDescription(request.description().trim());
        expense.setAmount(request.amount().setScale(2, RoundingMode.HALF_UP)); // always two decimal places
        expense.setDate(request.date());
        expense.setCategory(category);
    }
}
