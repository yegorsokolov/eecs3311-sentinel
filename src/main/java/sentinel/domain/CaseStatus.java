package sentinel.domain;

import java.nio.file.Path;
import java.net.URI;
import java.time.Instant;
import java.util.*;
import sentinel.domain.*;

public enum CaseStatus { DRAFT, READY, RUNNING, COMPLETED, PARTIAL, FAILED, PAUSED }
