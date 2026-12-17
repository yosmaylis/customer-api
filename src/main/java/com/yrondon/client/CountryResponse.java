package com.yrondon.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CountryResponse(Data data) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Data(List<Country> objects) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Country(Map<String, Demonym> demonyms) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Demonym(String m, String f) {
    }
}