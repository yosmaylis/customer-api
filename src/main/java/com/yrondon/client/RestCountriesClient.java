package com.yrondon.client;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import org.eclipse.microprofile.rest.client.annotation.ClientHeaderParam;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@RegisterRestClient(configKey = "restcountries")
@ClientHeaderParam(name = "Authorization", value = "Bearer ${restcountries.api-key}")
@Path("/countries/v5")
public interface RestCountriesClient {

    @GET
    @Path("/codes.alpha_2/{code}")
    CountryResponse getByAlpha2Code(@PathParam("code") String code,
                                    @QueryParam("response_fields") String responseFields);
}