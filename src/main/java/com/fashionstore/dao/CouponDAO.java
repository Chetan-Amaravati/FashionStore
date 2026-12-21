package com.fashionstore.dao;

import com.fashionstore.model.Coupon;

import java.sql.Connection;
import java.util.Optional;

public interface CouponDAO {

    Optional<Coupon> findActiveByCode(String code);

    Optional<Coupon> lockCouponByCode(Connection conn, String code);

    void incrementUsageInTransaction(Connection conn, int couponId);
}
