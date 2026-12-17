package com.yrondon.resource;

import com.yrondon.dto.CreateCustomerRequest;
import com.yrondon.dto.CustomerResponse;
import com.yrondon.dto.UpdateCustomerRequest;
import com.yrondon.service.CustomerService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.net.URI;
import java.util.List;

@Path("/api/v1/customers")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Customers", description = "Customer management operations")
public class CustomerResource {

    private final CustomerService customerService;

    public CustomerResource(CustomerService customerService) {
        this.customerService = customerService;
    }

    @POST
    @Operation(summary = "Create a new customer")
    public Response create(@Valid @NotNull CreateCustomerRequest request, @Context UriInfo uriInfo) {
        CustomerResponse created = customerService.create(request);
        URI location = uriInfo.getAbsolutePathBuilder()
                .path(String.valueOf(created.id()))
                .build();
        return Response.created(location).entity(created).build();
    }

    @GET
    @Operation(summary = "List all customers, optionally filtered by country code")
    public List<CustomerResponse> findAll(
            @QueryParam("country")
            @Pattern(regexp = "^[A-Za-z]{2}$", message = "Country must be a 2-letter ISO 3166 code")
            String country) {
        if (country == null) {
            return customerService.findAll();
        }
        return customerService.findByCountry(country);
    }

    @GET
    @Path("/{id}")
    @Operation(summary = "Get a customer by id")
    public CustomerResponse findById(@PathParam("id") Long id) {
        return customerService.findById(id);
    }

    @PATCH
    @Path("/{id}")
    @Operation(summary = "Update a customer's email, address, phone and/or country")
    public CustomerResponse update(@PathParam("id") Long id,
                                   @Valid @NotNull UpdateCustomerRequest request) {
        return customerService.update(id, request);
    }

    @DELETE
    @Path("/{id}")
    @Operation(summary = "Delete a customer by id")
    public Response delete(@PathParam("id") Long id) {
        customerService.delete(id);
        return Response.noContent().build();
    }
}