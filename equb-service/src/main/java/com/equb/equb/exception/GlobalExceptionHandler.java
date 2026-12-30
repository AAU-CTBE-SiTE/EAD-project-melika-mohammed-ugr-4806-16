package com.equb.equb.exception;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

// The parent class already turns Spring's own errors, such as broken JSON, into ProblemDetail.
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    // 400: @Valid found wrong fields. Adds one message per field.
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return handleExceptionInternal(ex, invalidFields(errors), headers, status, request);
    }

    // The same answer as above, because for the client this is also a wrong field.
    @ExceptionHandler(MemberLimitTooHighException.class)
    public ProblemDetail handleMemberLimitTooHigh(MemberLimitTooHighException ex) {
        return invalidFields(Map.of("memberLimit", ex.getMessage()));
    }

    @ExceptionHandler(EqubNotFoundException.class)
    public ProblemDetail handleNotFound(EqubNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler({WrongEqubStateException.class, EqubFullException.class, AlreadyMemberException.class,
            NotEnoughMembersException.class, NoCurrentRoundException.class, PaymentsMissingException.class,
            RoundAlreadyPaidOutException.class})
    public ProblemDetail handleConflict(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    // @Version found that another request changed the same equb first.
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail handleChangedAtTheSameMoment(OptimisticLockingFailureException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Someone else changed this equb at the same moment. Load it again");
    }

    @ExceptionHandler(NotAMemberException.class)
    public ProblemDetail handleNotAMember(NotAMemberException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler(PaymentServiceUnavailableException.class)
    public ProblemDetail handlePaymentServiceUnavailable(PaymentServiceUnavailableException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
    }

    // No token, or a token that is wrong or expired.
    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleNotLoggedIn(AuthenticationException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED,
                "Log in first. The token is missing, wrong or expired");
    }

    // Logged in, but with the wrong role.
    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Your role is not allowed to do this");
    }

    private static ProblemDetail invalidFields(Map<String, String> errors) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Some fields are not valid");
        problem.setProperty("errors", errors);
        return problem;
    }
}
