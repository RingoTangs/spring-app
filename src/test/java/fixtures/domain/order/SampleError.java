package fixtures.domain.order;

import org.springframework.http.HttpStatus;

public enum SampleError implements fixtures.shared.ErrorCode {
    INVALID;

    @Override
    public HttpStatus getHttpStatus() {
        return HttpStatus.BAD_REQUEST;
    }
}

class BadWeb {
    org.springframework.http.ResponseEntity<?> value;
}

class BadStatus {
    org.springframework.http.HttpStatusCode value;
}

class BadBean {
    org.springframework.stereotype.Service value;
}

class BadContext {
    org.springframework.context.ApplicationContext value;
}

class BadServlet {
    jakarta.servlet.ServletRequest value;
}
