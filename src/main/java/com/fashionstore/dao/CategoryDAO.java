package com.fashionstore.dao;

import com.fashionstore.model.Category;

import java.util.List;
import java.util.Optional;

public interface CategoryDAO {

    List<Category> getAllCategories();

    Optional<Category> getCategoryById(int categoryId);

    Optional<Category> getCategoryByName(String categoryName);

    Category create(String categoryName, String slug);

    boolean update(int categoryId, String categoryName, String slug);

    boolean delete(int categoryId);
}
