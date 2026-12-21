package com.fashionstore.dao;

import com.fashionstore.model.Coupon;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface CouponDAO {

    Optional<Coupon> findActiveByCode(String code);

    Optional<Coupon> lockCouponByCode(Connection conn, String code);

    void incrementUsageInTransaction(Connection conn, int couponId);

    List<Coupon> getAllCoupons();

    Coupon create(Coupon coupon);

    boolean setActive(int couponId, boolean active);

    boolean delete(int couponId);
}
