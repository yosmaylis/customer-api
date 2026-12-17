package com.yrondon.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateCustomerRequest(

        @Email(message = "Email must be valid")
        @Size(max = 100)
        String email,

        @Size(max = 200)
        String address,

        @Pattern(regexp = "^\\+?[0-9\\s-]{7,20}$", message = "Phone must contain only digits, spaces or dashes")
        String phone,

        @Pattern(regexp = "^[A-Za-z]{2}$", message = "Country code must be a 2-letter ISO 3166 code")
        String countryCode
) {
}