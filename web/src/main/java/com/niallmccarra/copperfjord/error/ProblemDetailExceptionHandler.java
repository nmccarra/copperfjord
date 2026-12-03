package com.niallmccarra.copperfjord.error;

import com.niallmccarra.copperfjord.exceptions.ConflictingReadingException;
import com.niallmccarra.copperfjord.exceptions.DomainValidationException;
import com.niallmccarra.copperfjord.exceptions.DuplicateSensorNameException;
import com.niallmccarra.copperfjord.exceptions.SensorNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns exceptions into RFC 9457 ProblemDetail responses ({@code application/problem+json}).
 *
 * <p>Domain exceptions say what went wrong; this class decides the HTTP status. Spring MVC's own
 * errors (malformed JSON, wrong parameter types, unsupported methods) are handled by {@link
 * ResponseEntityExceptionHandler}, which already produces ProblemDetail.
 */
@RestControllerAdvice
public class ProblemDetailExceptionHandler extends ResponseEntityExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(ProblemDetailExceptionHandler.class);

  @ExceptionHandler(DomainValidationException.class)
  ProblemDetail handleDomainValidation(
      DomainValidationException exception, HttpServletRequest request) {
    var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    problem.setTitle("Invalid request");
    return withInstance(problem, request);
  }

  @ExceptionHandler(SensorNotFoundException.class)
  ProblemDetail handleSensorNotFound(
      SensorNotFoundException exception, HttpServletRequest request) {
    var problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    problem.setTitle("Sensor not found");
    problem.setProperty("sensorId", exception.sensorId().value());
    return withInstance(problem, request);
  }

  @ExceptionHandler(DuplicateSensorNameException.class)
  ProblemDetail handleDuplicateSensorName(
      DuplicateSensorNameException exception, HttpServletRequest request) {
    var problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    problem.setTitle("Sensor already exists");
    problem.setProperty("name", exception.name());
    return withInstance(problem, request);
  }

  /** Lists each conflicting reading, so the sensor's owner can see what differs. */
  @ExceptionHandler(ConflictingReadingException.class)
  ProblemDetail handleConflictingReading(
      ConflictingReadingException exception, HttpServletRequest request) {
    var problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    problem.setTitle("Reading already stored with a different value");
    problem.setProperty(
        "conflicts",
        exception.conflicts().stream()
            .map(conflict ->
                Map.of(
                    "sensorId", conflict.sensorId().value(),
                    "metric", conflict.metric().apiName(),
                    "recordedAt", conflict.recordedAt().toString(),
                    "storedValue", conflict.storedValue(),
                    "sentValue", conflict.sentValue()))
            .toList());
    return withInstance(problem, request);
  }

  /** Anything unexpected: log the details, but never return them to the client. */
  @ExceptionHandler(Exception.class)
  ProblemDetail handleUnexpected(Exception exception, HttpServletRequest request) {
    log.error("Unexpected error handling {}", request.getRequestURI(), exception);
    var problem =
        ProblemDetail.forStatusAndDetail(
            HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.");
    problem.setTitle("Internal server error");
    return withInstance(problem, request);
  }

  /** Adds the request path as {@code instance} to Spring MVC's own errors too. */
  @Override
  protected ResponseEntity<Object> handleExceptionInternal(
      Exception exception,
      @Nullable Object body,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    if (body instanceof ProblemDetail problem
        && problem.getInstance() == null
        && request instanceof ServletWebRequest servletRequest) {
      withInstance(problem, servletRequest.getRequest());
    }
    return super.handleExceptionInternal(exception, body, headers, status, request);
  }

  private static ProblemDetail withInstance(ProblemDetail problem, HttpServletRequest request) {
    problem.setInstance(URI.create(request.getRequestURI()));
    return problem;
  }

  /** Bean Validation failures on request bodies: list each invalid field and why. */
  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException exception,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    var problem = exception.getBody();
    problem.setTitle("Invalid request");
    problem.setProperty(
        "errors",
        exception.getBindingResult().getFieldErrors().stream()
            .map(error ->
                Map.of(
                    "field",
                    error.getField(),
                    "message",
                    Objects.requireNonNullElse(error.getDefaultMessage(), "is invalid")))
            .toList());
    return handleExceptionInternal(exception, problem, headers, status, request);
  }

  /**
   * Bodies that can't be parsed: malformed JSON, wrong types, or a timestamp without an offset. The
   * parser's own message can expose internals, so give a fixed, helpful one instead.
   */
  @Override
  protected ResponseEntity<Object> handleHttpMessageNotReadable(
      HttpMessageNotReadableException exception,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    var problem =
        ProblemDetail.forStatusAndDetail(
            status,
            "The request body could not be read. Check that it is valid JSON, that values have the"
                + " right types, and that timestamps include an offset, for example"
                + " 2026-11-28T14:00:00Z.");
    problem.setTitle("Unreadable request body");
    return handleExceptionInternal(exception, problem, headers, status, request);
  }
}
