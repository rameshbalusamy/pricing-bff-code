package com.hdsdigital.pricing.bff.filter;

import com.hdsdigital.pricing.bff.service.OboTokenService;
import io.micronaut.context.annotation.Requires;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.MediaType;
import io.micronaut.http.server.exceptions.ExceptionHandler;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Global handler for OBO exchange failures.
 *
 * <p>PRI-3137 — Returns a structured 502 JSON response when the OBO token
 * exchange fails (e.g. AADSTS65001 — pricing-bff not pre-authorized on
 * pricing-svc-csp).
 */
@Singleton
@Requires(classes = {OboTokenService.OboExchangeException.class, ExceptionHandler.class})
public class OboExceptionHandler
        implements ExceptionHandler<OboTokenService.OboExchangeException, HttpResponse<OboExceptionHandler.ErrorBody>> {

    private static final Logger LOG = LoggerFactory.getLogger(OboExceptionHandler.class);

    @Override
    public HttpResponse<ErrorBody> handle(HttpRequest request,
                                          OboTokenService.OboExchangeException exception) {
        LOG.error("OBO exchange failed for {}: {}", request.getPath(), exception.getMessage());
        ErrorBody body = new ErrorBody(
                "OBO_EXCHANGE_FAILED",
                "Could not obtain downstream token. " +
                "Verify PRI-3137: pricing-bff pre-authorized on pricing-svc-csp.",
                exception.getMessage());
        return HttpResponse.<ErrorBody>serverError()
                .body(body)
                .contentType(MediaType.APPLICATION_JSON_TYPE);
    }

    @Serdeable
    public record ErrorBody(String code, String message, String detail) {}
}
