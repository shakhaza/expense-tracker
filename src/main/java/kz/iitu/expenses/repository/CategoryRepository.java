package kz.iitu.expenses.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import kz.iitu.expenses.model.Category;

// Spring Data creates the implementation: save, findAll, findById, delete...
public interface CategoryRepository extends JpaRepository<Category, Long> {

    // The query is built from the method name
    boolean existsByNameIgnoreCase(String name);
}
