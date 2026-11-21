package sentinel.persistence;

import java.nio.file.Path;
import java.net.URI;
import java.time.Instant;
import java.util.*;
import sentinel.domain.*;

public interface CaseRepository {
    int save(CaseSnapshot snapshot);
    Investigation load(UUID id);
    List<CaseSummary> list();
}
