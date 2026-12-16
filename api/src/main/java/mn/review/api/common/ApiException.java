package mn.review.api.common;

import org.springframework.http.HttpStatus;

import java.util.List;

/** Хэрэглэгчид монгол хэлээр харуулах алдаа. */
public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final List<String> fields;

    public ApiException(HttpStatus status, String message, String... fields) {
        super(message);
        this.status = status;
        this.fields = List.of(fields);
    }

    public static ApiException bad(String message, String... fields) {
        return new ApiException(HttpStatus.BAD_REQUEST, message, fields);
    }

    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, message);
    }

    public static ApiException forbidden(String message) {
        return new ApiException(HttpStatus.FORBIDDEN, message);
    }

    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, message);
    }

    public HttpStatus getStatus() {
        return status;
    }

    public List<String> getFields() {
        return fields;
    }
}
