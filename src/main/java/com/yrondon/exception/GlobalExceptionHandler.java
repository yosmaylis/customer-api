package com.yrondon.exception;

import com.yrondon.dto.ErrorResponse;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

public class GlobalExceptionHandler {

    private static final Logger LOG = Logger.getLogger(GlobalExceptionHandler.class);

    @ServerExceptionMapper
    public Response handleCustomerNotFound(CustomerNotFoundException exception) {
        return buildResponse(Response.Status.NOT_FOUND, exception.getMessage());
    }

    @ServerExceptionMapper
    public Response handleDuplicateEmail(DuplicateEmailException exception) {
        return buildResponse(Response.Status.CONFLICT, exception.getMessage());
    }

    @ServerExceptionMapper
    public Response handleInvalidCountry(InvalidCountryException exception) {
        return buildResponse(Response.Status.BAD_REQUEST, exception.getMessage());
    }

    @ServerExceptionMapper
    public Response handleExternalService(ExternalServiceException exception) {
        LOG.error("Error calling the country service", exception);
        return buildResponse(Response.Status.SERVICE_UNAVAILABLE,
                "The country service is currently unavailable. Please try again later.");
    }

    private Response buildResponse(Response.Status status, String message) {
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(ErrorResponse.of(status, message))
                .build();
    }
}