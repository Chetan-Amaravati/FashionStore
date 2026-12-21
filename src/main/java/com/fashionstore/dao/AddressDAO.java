package com.fashionstore.dao;

import com.fashionstore.model.Address;

import java.util.List;
import java.util.Optional;

public interface AddressDAO {

    List<Address> getAddressesByUser(int userId);

    Optional<Address> getAddressByIdForUser(int addressId, int userId);

    int createAddress(Address address);

    boolean deleteAddress(int addressId, int userId);

    void setDefaultAddress(int addressId, int userId);
}
