package com.yrondon.service;

import com.yrondon.client.CountryResponse;
import com.yrondon.client.RestCountriesClient;
import com.yrondon.exception.ExternalServiceException;
import com.yrondon.exception.InvalidCountryException;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CountryServiceTest {

    private static final String DEMONYMS_FIELD = "demonyms";

    @Mock
    RestCountriesClient restCountriesClient;

    CountryService countryService;

    @BeforeEach
    void setUp() {
        countryService = new CountryService(restCountriesClient);
    }

    @Test
    void getDemonym_returnsEnglishMasculineDemonym_whenCountryExists() {
        // Arrange
        CountryResponse response = responseWithDemonyms(
                Map.of("eng", new CountryResponse.Demonym("Dominican", "Dominican")));
        when(restCountriesClient.getByAlpha2Code("DO", DEMONYMS_FIELD)).thenReturn(response);

        // Act
        String demonym = countryService.getDemonym("DO");

        // Assert
        assertEquals("Dominican", demonym);
    }

    @Test
    void getDemonym_returnsNull_whenEnglishDemonymIsMissing() {
        CountryResponse response = responseWithDemonyms(
                Map.of("fra", new CountryResponse.Demonym("Dominicaine", "Dominicain")));
        when(restCountriesClient.getByAlpha2Code("DO", DEMONYMS_FIELD)).thenReturn(response);

        String demonym = countryService.getDemonym("DO");

        assertNull(demonym);
    }

    @Test
    void getDemonym_throwsInvalidCountry_whenNoCountryIsReturned() {
        CountryResponse emptyResponse = new CountryResponse(new CountryResponse.Data(List.of()));
        when(restCountriesClient.getByAlpha2Code("XX", DEMONYMS_FIELD)).thenReturn(emptyResponse);

        assertThrows(InvalidCountryException.class, () -> countryService.getDemonym("XX"));
    }

    @Test
    void getDemonym_throwsInvalidCountry_whenApiReturnsNotFound() {
        when(restCountriesClient.getByAlpha2Code("XX", DEMONYMS_FIELD))
                .thenThrow(new WebApplicationException(404));

        assertThrows(InvalidCountryException.class, () -> countryService.getDemonym("XX"));
    }

    @Test
    void getDemonym_throwsExternalService_whenApiReturnsServerError() {
        when(restCountriesClient.getByAlpha2Code("DO", DEMONYMS_FIELD))
                .thenThrow(new WebApplicationException(500));

        assertThrows(ExternalServiceException.class, () -> countryService.getDemonym("DO"));
    }

    @Test
    void getDemonym_throwsExternalService_whenApiIsUnreachable() {
        when(restCountriesClient.getByAlpha2Code("DO", DEMONYMS_FIELD))
                .thenThrow(new ProcessingException("Connection refused"));

        assertThrows(ExternalServiceException.class, () -> countryService.getDemonym("DO"));
    }

    private CountryResponse responseWithDemonyms(Map<String, CountryResponse.Demonym> demonyms) {
        return new CountryResponse(new CountryResponse.Data(
                List.of(new CountryResponse.Country(demonyms))));
    }
}