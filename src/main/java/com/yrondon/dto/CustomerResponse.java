package com.yrondon.dto;

import com.yrondon.entity.Customer;

public record CustomerResponse(
        Long id,
        String firstName,
        String middleName,
        String lastName,
        String secondLastName,
        String email,
        String address,
        String phone,
        String countryCode,
        String demonym
) {

    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getFirstName(),
                customer.getMiddleName(),
                customer.getLastName(),
                customer.getSecondLastName(),
                customer.getEmail(),
                customer.getAddress(),
                customer.getPhone(),
                customer.getCountryCode(),
                customer.getDemonym()
        );
    }
}