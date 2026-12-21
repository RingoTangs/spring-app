package fixtures.domain.order;

public interface Repository {
    fixtures.shared.Value load();
}

class BadDomain {
    org.springframework.http.HttpStatus x;
}

class BadReverse {
    fixtures.application.UseCase x;
}
