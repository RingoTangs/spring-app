package fixtures.shared;

import org.springframework.http.HttpStatus;

public interface ErrorCode {
    HttpStatus getHttpStatus();
}

class BadSharedWeb {
    org.springframework.http.ResponseEntity<?> value;
}
