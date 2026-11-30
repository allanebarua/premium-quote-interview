package ke.apa.api.quote;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import ke.apa.api.quote.QuoteDtos.CreateQuoteRequest;
import ke.apa.api.quote.QuoteDtos.QuoteResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class QuoteController {

    private final QuoteService service;

    public QuoteController(QuoteService service) {
        this.service = service;
    }

    @PostMapping("/api/quotes")
    public ResponseEntity<QuoteResponse> create(@Valid @RequestBody CreateQuoteRequest request) {
        QuoteResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/quotes/" + created.id())).body(created);
    }

    @GetMapping("/api/quotes/{id}")
    public QuoteResponse get(@PathVariable long id) {
        return service.get(id);
    }

    @PostMapping("/api/quotes/{id}/purchase")
    public QuoteResponse purchase(@PathVariable long id) {
        return service.purchase(id);
    }

    @PostMapping("/api/quotes/{id}/cancel")
    public QuoteResponse cancel(@PathVariable long id) {
        return service.cancel(id);
    }

    /** Bought quotes, newest purchase first. A staff view: there is no login yet. */
    @GetMapping("/api/policies")
    public List<QuoteResponse> policies() {
        return service.policies();
    }
}
