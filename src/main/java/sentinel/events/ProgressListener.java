package sentinel.events;

import java.nio.file.Path;
import java.net.URI;
import java.time.Instant;
import java.util.*;
import sentinel.domain.*;

public interface ProgressListener {
    void update(ProgressEvent event);
}
