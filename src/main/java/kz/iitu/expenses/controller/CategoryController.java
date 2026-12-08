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

import kz.iitu.expenses.model.Category;
import kz.iitu.expenses.model.CategoryRequest;
import kz.iitu.expenses.service.CategoryService;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;

    // Constructor injection: Spring passes the service here
    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    // GET /api/categories
    @GetMapping
    public List<Category> getCategories() {
        return categoryService.getAll();
    }

    // POST /api/categories
    @PostMapping
    public ResponseEntity<Object> createCategory(@RequestBody CategoryRequest request) {
        String error = categoryService.validate(request);
        if (error != null) {
            return error(HttpStatus.BAD_REQUEST, error); // 400
        }
        if (categoryService.nameExists(request.name())) {
            return error(HttpStatus.CONFLICT, "Category with this name already exists"); // 409
        }
        Category created = categoryService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created); // 201
    }

    // PUT /api/categories/1 - renames a category
    @PutMapping("/{id}")
    public ResponseEntity<Object> updateCategory(@PathVariable Long id, @RequestBody CategoryRequest request) {
        String error = categoryService.validate(request);
        if (error != null) {
            return error(HttpStatus.BAD_REQUEST, error); // 400
        }
        Category category = categoryService.getById(id);
        if (category == null) {
            return error(HttpStatus.NOT_FOUND, "Category with id " + id + " not found"); // 404
        }
        if (categoryService.nameExistsForOther(request.name(), id)) {
            return error(HttpStatus.CONFLICT, "Category with this name already exists"); // 409
        }
        Category updated = categoryService.update(category, request);
        return ResponseEntity.ok(updated); // 200
    }

    // DELETE /api/categories/1
    @DeleteMapping("/{id}")
    public ResponseEntity<Object> deleteCategory(@PathVariable Long id) {
        Category category = categoryService.getById(id);
        if (category == null) {
            return error(HttpStatus.NOT_FOUND, "Category with id " + id + " not found"); // 404
        }
        if (categoryService.hasExpenses(id)) {
            return error(HttpStatus.CONFLICT, "Category is used by expenses and cannot be deleted"); // 409
        }
        categoryService.delete(category);
        return ResponseEntity.noContent().build(); // 204
    }

    // Error response with a JSON body: {"message": "..."}
    private ResponseEntity<Object> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }
}
