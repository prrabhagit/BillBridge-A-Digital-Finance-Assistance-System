package com.billbridge.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/** Writes RFC 7807 responses from servlet filters, where @RestControllerAdvice does not apply. */
public final class ProblemResponses {

    private ProblemResponses() {}

    public static void write(HttpServletResponse response, ObjectMapper mapper, HttpStatus status,
                             String code, String detail) throws IOException {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(status.getReasonPhrase());
        pd.setProperty("code", code);
        response.setStatus(status.value());
        response.setContentType("application/problem+json");
        mapper.writeValue(response.getOutputStream(), pd);
    }
}
