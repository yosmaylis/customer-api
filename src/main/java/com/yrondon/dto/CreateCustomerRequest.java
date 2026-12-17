package com.yrondon.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateCustomerRequest(

        @NotBlank(message = "First name is required")
        @Size(max = 50)
        String firstName,

        @Size(max = 50)
        String middleName,

        @NotBlank(message = "Last name is required")
        @Size(max = 50)
        String lastName,

        @Size(max = 50)
        String secondLastName,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 100)
        String email,

        @NotBlank(message = "Address is required")
        @Size(max = 200)
        String address,

        @NotBlank(message = "Phone is required")
        @Pattern(regexp = "^\\+?[0-9\\s-]{7,20}$", message = "Phone must contain only digits, spaces or dashes")
        String phone,

        @NotBlank(message = "Country code is required")
        @Pattern(regexp = "^[A-Za-z]{2}$", message = "Country code must be a 2-letter ISO 3166 code")
        String countryCode
) {
}