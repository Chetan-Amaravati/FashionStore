package com.fashionstore.dao;

import com.fashionstore.model.Color;

import java.util.List;
import java.util.Optional;

public interface ColorDAO {

    List<Color> getAllColors();

    Optional<Color> getColorById(int colorId);

    Optional<Color> getColorByName(String colorName);

    Color create(String colorName, String hexCode);

    boolean delete(int colorId);
}
