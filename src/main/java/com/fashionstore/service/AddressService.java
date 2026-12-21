package com.fashionstore.service;

import com.fashionstore.dao.AddressDAO;
import com.fashionstore.model.Address;
import com.fashionstore.util.ValidationUtil;

import java.util.List;
import java.util.Objects;

/**
 * Manages customer delivery addresses.
 */
public class AddressService {

    private final AddressDAO addressDAO;

    public AddressService(AddressDAO addressDAO) {
        this.addressDAO = Objects.requireNonNull(addressDAO, "addressDAO must not be null");
    }

    public List<Address> getAddressesForUser(int userId) {
        return addressDAO.getAddressesByUser(userId);
    }

    public int addAddress(Address address) {
        address.setLabel(ValidationUtil.requireName(
                address.getLabel() != null ? address.getLabel() : "Home", "Address label"));
        address.setRecipientName(ValidationUtil.requireName(address.getRecipientName(), "Recipient name"));
        address.setPhone(ValidationUtil.requirePhone(address.getPhone()));
        address.setLine1(ValidationUtil.requireAddress(address.getLine1()));
        address.setCity(ValidationUtil.requireName(address.getCity(), "City"));
        address.setState(ValidationUtil.requireName(address.getState(), "State"));
        String pin = ValidationUtil.trimToNull(address.getPostalCode());
        if (pin == null || pin.length() < 4 || pin.length() > 15) {
            throw new com.fashionstore.exception.ValidationException("Postal code must be 4 to 15 characters");
        }
        address.setPostalCode(pin);
        if (address.getCountry() == null || address.getCountry().isBlank()) {
            address.setCountry("India");
        }
        return addressDAO.createAddress(address);
    }

    public boolean deleteAddress(int addressId, int userId) {
        return addressDAO.deleteAddress(addressId, userId);
    }

    public void setDefaultAddress(int addressId, int userId) {
        addressDAO.setDefaultAddress(addressId, userId);
    }
}
