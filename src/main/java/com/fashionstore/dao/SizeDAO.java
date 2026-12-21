package com.fashionstore.dao;

import com.fashionstore.model.Size;

import java.util.List;
import java.util.Optional;

public interface SizeDAO {

    List<Size> getAllSizes();

    Optional<Size> getSizeById(int sizeId);

    Optional<Size> getSizeByName(String sizeName);

    Size create(String sizeName);

    boolean delete(int sizeId);
}
