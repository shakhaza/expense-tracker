package kz.iitu.expenses.model;

// JSON body of POST /api/categories and PUT /api/categories/{id}
public record CategoryRequest(String name) {
}
