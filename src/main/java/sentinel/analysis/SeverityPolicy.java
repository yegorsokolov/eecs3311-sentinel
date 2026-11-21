package sentinel.analysis;

import java.nio.file.Path;
import java.net.URI;
import java.time.Instant;
import java.util.*;
import sentinel.domain.*;

public interface SeverityPolicy {
    Severity assess(Facts facts);
}
