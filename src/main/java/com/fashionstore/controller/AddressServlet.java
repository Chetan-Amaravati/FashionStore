package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.Address;
import com.fashionstore.model.User;
import com.fashionstore.service.AddressService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet("/addresses")
public class AddressServlet extends HttpServlet {

    private AddressService addressService;

    @Override
    public void init() {
        addressService = ServiceRegistry.from(getServletContext()).getAddressService();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User user = (User) session.getAttribute("user");
        String action = request.getParameter("action");

        try {
            if ("delete".equals(action)) {
                int addressId = Integer.parseInt(request.getParameter("addressId"));
                addressService.deleteAddress(addressId, user.getUserId());
                session.setAttribute("flashSuccess", "Address removed.");
            } else if ("default".equals(action)) {
                int addressId = Integer.parseInt(request.getParameter("addressId"));
                addressService.setDefaultAddress(addressId, user.getUserId());
                session.setAttribute("flashSuccess", "Default delivery address updated.");
            } else {
                Address address = new Address();
                address.setUserId(user.getUserId());
                address.setLabel(request.getParameter("label"));
                address.setRecipientName(request.getParameter("recipientName"));
                address.setPhone(request.getParameter("phone"));
                address.setLine1(request.getParameter("line1"));
                address.setLine2(request.getParameter("line2"));
                address.setCity(request.getParameter("city"));
                address.setState(request.getParameter("state"));
                address.setPostalCode(request.getParameter("postalCode"));
                address.setDefaultAddress("on".equals(request.getParameter("isDefault"))
                        || "true".equalsIgnoreCase(request.getParameter("isDefault")));
                addressService.addAddress(address);
                session.setAttribute("flashSuccess", "Delivery address saved.");
            }
        } catch (ValidationException | NumberFormatException ex) {
            session.setAttribute("flashError", ex.getMessage() != null ? ex.getMessage() : "Invalid address input");
        }

        String returnTo = request.getParameter("returnTo");
        String target = "/checkout".equals(returnTo) ? "/checkout" : "/profile";
        response.sendRedirect(request.getContextPath() + target);
    }
}
