package kz.iitu.expenses.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import kz.iitu.expenses.model.CategoryTotal;
import kz.iitu.expenses.model.Expense;
import kz.iitu.expenses.model.ExpenseRequest;
import kz.iitu.expenses.service.ExpenseService;

@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;

    // Constructor injection: Spring passes the service here
    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    // GET /api/expenses
    @GetMapping
    public List<Expense> getExpenses() {
        return expenseService.getAll();
    }

    // GET /api/expenses/summary - total amount for each category
    @GetMapping("/summary")
    public List<CategoryTotal> getSummary() {
        return expenseService.getTotalsByCategory();
    }

    // GET /api/expenses/1
    @GetMapping("/{id}")
    public ResponseEntity<Object> getExpense(@PathVariable Long id) {
        Expense expense = expenseService.getById(id);
        if (expense == null) {
            return notFound(id); // 404
        }
        return ResponseEntity.ok(expense); // 200
    }

    // POST /api/expenses
    @PostMapping
    public ResponseEntity<Object> createExpense(@RequestBody ExpenseRequest request) {
        String error = expenseService.validate(request);
        if (error != null) {
            return error(HttpStatus.BAD_REQUEST, error); // 400
        }
        Expense created = expenseService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created); // 201
    }

    // PUT /api/expenses/1
    @PutMapping("/{id}")
    public ResponseEntity<Object> updateExpense(@PathVariable Long id, @RequestBody ExpenseRequest request) {
        String error = expenseService.validate(request);
        if (error != null) {
            return error(HttpStatus.BAD_REQUEST, error); // 400
        }
        Expense updated = expenseService.update(id, request);
        if (updated == null) {
            return notFound(id); // 404
        }
        return ResponseEntity.ok(updated); // 200
    }

    // DELETE /api/expenses/1
    @DeleteMapping("/{id}")
    public ResponseEntity<Object> deleteExpense(@PathVariable Long id) {
        boolean deleted = expenseService.delete(id);
        if (!deleted) {
            return notFound(id); // 404
        }
        return ResponseEntity.noContent().build(); // 204
    }

    private ResponseEntity<Object> notFound(Long id) {
        return error(HttpStatus.NOT_FOUND, "Expense with id " + id + " not found");
    }

    // Error response with a JSON body: {"message": "..."}
    private ResponseEntity<Object> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }
}
