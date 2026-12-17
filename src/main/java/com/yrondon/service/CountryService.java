package com.yrondon.service;

import com.yrondon.client.CountryResponse;
import com.yrondon.client.RestCountriesClient;
import com.yrondon.exception.ExternalServiceException;
import com.yrondon.exception.InvalidCountryException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.util.List;
import java.util.Map;

@ApplicationScoped
public class CountryService {

    private static final String DEMONYMS_FIELD = "demonyms";
    private static final String ENGLISH = "eng";

    private final RestCountriesClient restCountriesClient;

    public CountryService(@RestClient RestCountriesClient restCountriesClient) {
        this.restCountriesClient = restCountriesClient;
    }

    public String getDemonym(String countryCode) {
        CountryResponse response = callCountryApi(countryCode);

        if (response == null || response.data() == null) {
            throw new InvalidCountryException(countryCode);
        }

        List<CountryResponse.Country> countries = response.data().objects();
        if (countries == null || countries.isEmpty()) {
            throw new InvalidCountryException(countryCode);
        }

        Map<String, CountryResponse.Demonym> demonyms = countries.get(0).demonyms();
        if (demonyms == null || !demonyms.containsKey(ENGLISH)) {
            return null;
        }

        return demonyms.get(ENGLISH).m();
    }

    private CountryResponse callCountryApi(String countryCode) {
        try {
            return restCountriesClient.getByAlpha2Code(countryCode, DEMONYMS_FIELD);
        } catch (WebApplicationException e) {
            if (e.getResponse().getStatus() == 404) {
                throw new InvalidCountryException(countryCode);
            }
            throw new ExternalServiceException("Country service returned an error", e);
        } catch (ProcessingException e) {
            throw new ExternalServiceException("Country service is unavailable", e);
        }
    }
}