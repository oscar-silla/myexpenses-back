package com.myexpenses.monolith.infrastructure.rest.error;

import com.myexpenses.monolith.domain.exception.DomainException;
import com.myexpenses.monolith.infrastructure.rest.dto.FieldError;
import com.myexpenses.monolith.infrastructure.rest.dto.Problem;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Traduce excepciones a Problem Details (RFC 9457, application/problem+json) con codigo estable. */
@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class RestExceptionHandler {

	static final String VALIDATION_ERROR = "VALIDATION_ERROR";
	static final String INTERNAL_ERROR = "INTERNAL_ERROR";
	private static final String ABOUT_BLANK = "about:blank";

	private final ErrorStatusResolver statusResolver;

	@ExceptionHandler(DomainException.class)
	public ResponseEntity<Problem> handleDomain(DomainException ex, HttpServletRequest request) {
		HttpStatus status = statusResolver.resolve(ex);
		log.warn("Domain error code={} status={} path={}: {}", ex.code(), status.value(), request.getRequestURI(),
				ex.getMessage());
		return problem(status, title(ex.code()), ex.getMessage(), ex.code(), request, List.of());
	}

	@ExceptionHandler(InvalidRequestException.class)
	public ResponseEntity<Problem> handleInvalidRequest(InvalidRequestException ex, HttpServletRequest request) {
		log.warn("Invalid request path={} field={}: {}", request.getRequestURI(), ex.getField(), ex.getMessage());
		return validation(request, List.of(new FieldError(ex.getField(), ex.getMessage())));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<Problem> handleBodyValidation(MethodArgumentNotValidException ex,
			HttpServletRequest request) {
		List<FieldError> errors = ex.getBindingResult().getFieldErrors().stream()
				.map(e -> new FieldError(e.getField(), e.getDefaultMessage()))
				.toList();
		log.warn("Body validation failed path={} errors={}", request.getRequestURI(), errors.size());
		return validation(request, errors);
	}

	@ExceptionHandler(HandlerMethodValidationException.class)
	public ResponseEntity<Problem> handleMethodValidation(HandlerMethodValidationException ex,
			HttpServletRequest request) {
		List<FieldError> errors = ex.getParameterValidationResults().stream()
				.flatMap(result -> toFieldErrors(result).stream())
				.toList();
		log.warn("Parameter validation failed path={} errors={}", request.getRequestURI(), errors.size());
		return validation(request, errors);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<Problem> handleConstraintViolation(ConstraintViolationException ex,
			HttpServletRequest request) {
		List<FieldError> errors = ex.getConstraintViolations().stream()
				.map(v -> new FieldError(lastNode(v), v.getMessage()))
				.toList();
		log.warn("Constraint violation path={} errors={}", request.getRequestURI(), errors.size());
		return validation(request, errors);
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<Problem> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
			HttpServletRequest request) {
		log.warn("Malformed parameter path={} name={}", request.getRequestURI(), ex.getName());
		return validation(request, List.of(new FieldError(ex.getName(), "has an invalid value")));
	}

	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ResponseEntity<Problem> handleMissingParameter(MissingServletRequestParameterException ex,
			HttpServletRequest request) {
		log.warn("Missing parameter path={} name={}", request.getRequestURI(), ex.getParameterName());
		return validation(request, List.of(new FieldError(ex.getParameterName(), "is required")));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<Problem> handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
		log.warn("Unreadable request body path={}", request.getRequestURI());
		return validation(request, List.of(new FieldError("body", "is missing or malformed")));
	}

	/** Errores HTTP de Spring (404, 405, 415...): se conserva su status y se evita convertirlos en 500. */
	@ExceptionHandler(org.springframework.web.ErrorResponseException.class)
	public ResponseEntity<Problem> handleErrorResponse(ErrorResponse ex, HttpServletRequest request) {
		HttpStatusCode status = ex.getStatusCode();
		log.warn("HTTP error status={} path={}", status.value(), request.getRequestURI());
		String code = HttpStatus.resolve(status.value()) != null
				? HttpStatus.valueOf(status.value()).name() : "HTTP_ERROR";
		return problem(status, HttpStatus.valueOf(status.value()).getReasonPhrase(), null, code, request, List.of(),
				ex.getHeaders());
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<Problem> handleUnexpected(Exception ex, HttpServletRequest request) throws Exception {
		if (ex instanceof ErrorResponse errorResponse) {
			return handleErrorResponse(errorResponse, request);
		}
		log.error("Unexpected error path={}", request.getRequestURI(), ex);
		return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Internal error", null, INTERNAL_ERROR, request, List.of());
	}

	private ResponseEntity<Problem> validation(HttpServletRequest request, List<FieldError> errors) {
		return problem(HttpStatus.BAD_REQUEST, "Validation error", "Request validation failed", VALIDATION_ERROR,
				request, errors);
	}

	private ResponseEntity<Problem> problem(HttpStatusCode status, String title, String detail, String code,
			HttpServletRequest request, List<FieldError> errors) {
		return problem(status, title, detail, code, request, errors, HttpHeaders.EMPTY);
	}

	private ResponseEntity<Problem> problem(HttpStatusCode status, String title, String detail, String code,
			HttpServletRequest request, List<FieldError> errors, HttpHeaders headers) {
		Problem body = new Problem(status.value(), code)
				.type(ABOUT_BLANK)
				.title(title)
				.detail(detail)
				.instance(request.getRequestURI());
		body.setErrors(errors);
		return ResponseEntity.status(status).headers(headers).contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.body(body);
	}

	private List<FieldError> toFieldErrors(ParameterValidationResult result) {
		if (result instanceof ParameterErrors parameterErrors) {
			return parameterErrors.getFieldErrors().stream()
					.map(e -> new FieldError(e.getField(), e.getDefaultMessage()))
					.toList();
		}
		String name = parameterName(result.getMethodParameter());
		return result.getResolvableErrors().stream()
				.map(e -> new FieldError(name, e.getDefaultMessage()))
				.toList();
	}

	private String parameterName(MethodParameter parameter) {
		RequestParam annotation = parameter.getParameterAnnotation(RequestParam.class);
		if (annotation != null && !annotation.value().isEmpty()) {
			return annotation.value();
		}
		String name = parameter.getParameterName();
		return name != null ? name : "parameter";
	}

	private String lastNode(ConstraintViolation<?> violation) {
		String path = violation.getPropertyPath().toString();
		return path.substring(path.lastIndexOf('.') + 1);
	}

	private String title(String code) {
		String lower = code.replace('_', ' ').toLowerCase();
		return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
	}
}
