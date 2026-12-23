package com.gdgguadalajara.security;

import java.util.Map;

import com.gdgguadalajara.common.model.DomainException;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class DomainExceptionMapper implements ExceptionMapper<DomainException> {

    @Override
    public Response toResponse(DomainException exception) {
        var message = exception.getMessage() != null ? exception.getMessage() : "Error en la solicitud";
        return Response.status(exception.getStatusCode())
                .entity(Map.of("message", message))
                .type(MediaType.APPLICATION_JSON)
                .build();
    }
}
