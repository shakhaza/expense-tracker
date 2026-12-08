package kz.iitu.expenses.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import kz.iitu.expenses.model.Category;
import kz.iitu.expenses.model.CategoryRequest;
import kz.iitu.expenses.repository.CategoryRepository;
import kz.iitu.expenses.repository.ExpenseRepository;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ExpenseRepository expenseRepository;

    // Constructor injection: Spring passes the repositories here
    public CategoryService(CategoryRepository categoryRepository, ExpenseRepository expenseRepository) {
        this.categoryRepository = categoryRepository;
        this.expenseRepository = expenseRepository;
    }

    public List<Category> getAll() {
        return categoryRepository.findAll(Sort.by("name"));
    }

    // Returns null if there is no category with this id
    public Category getById(Long id) {
        return categoryRepository.findById(id).orElse(null);
    }

    // Returns an error message, or null if the data is valid
    public String validate(CategoryRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            return "Category name must not be blank";
        }
        if (request.name().trim().length() > 50) {
            return "Category name must be at most 50 characters";
        }
        return null;
    }

    public boolean nameExists(String name) {
        return categoryRepository.existsByNameIgnoreCase(name.trim());
    }

    public Category create(CategoryRequest request) {
        Category category = new Category();
        category.setName(request.name().trim());
        return categoryRepository.save(category); // the database generates the id
    }

    // Checks the new name against the other categories only,
    // so a category can be renamed from "food" to "Food"
    public boolean nameExistsForOther(String name, Long id) {
        return categoryRepository.existsByNameIgnoreCaseAndIdNot(name.trim(), id);
    }

    // Renames the category. Expenses keep their category_id, so they show the new name.
    public Category update(Category category, CategoryRequest request) {
        category.setName(request.name().trim());
        return categoryRepository.save(category);
    }

    // A category that is used by expenses cannot be deleted because of the foreign key
    public boolean hasExpenses(Long id) {
        return expenseRepository.existsByCategoryId(id);
    }

    public void delete(Category category) {
        categoryRepository.delete(category);
    }
}
