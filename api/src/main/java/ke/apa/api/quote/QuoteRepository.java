package ke.apa.api.quote;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuoteRepository extends JpaRepository<Quote, Long> {

    List<Quote> findByStatusOrderByDecidedAtDescIdDesc(QuoteStatus status);
}
