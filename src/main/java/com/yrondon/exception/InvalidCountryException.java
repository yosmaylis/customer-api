package com.yrondon.exception;

public class InvalidCountryException extends RuntimeException {

    public InvalidCountryException(String countryCode) {
        super("Country code " + countryCode + " is not a valid ISO 3166 code");
    }
}