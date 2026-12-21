package com.fashionstore.dao;

import com.fashionstore.model.FlashSale;

import java.util.List;
import java.util.Optional;

public interface FlashSaleDAO {

    List<FlashSale> getActiveFlashSales();

    Optional<FlashSale> getActiveFlashSaleForProduct(int productId);

    FlashSale create(FlashSale sale);

    boolean deactivate(int flashSaleId);
}
