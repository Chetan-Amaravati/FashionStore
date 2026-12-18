package com.fashionstore.dao;

import com.fashionstore.model.Category;

import java.util.List;
import java.util.Optional;

public interface CategoryDAO {

    List<Category> getAllCategories();

    Optional<Category> getCategoryById(int categoryId);

    Optional<Category> getCategoryByName(String categoryName);
}
