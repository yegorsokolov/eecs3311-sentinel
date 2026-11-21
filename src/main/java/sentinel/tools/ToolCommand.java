package sentinel.tools;

import java.nio.file.Path;
import java.net.URI;
import java.time.Instant;
import java.util.*;
import sentinel.domain.*;

public interface ToolCommand {
    ToolResult execute(ToolCall call);
}
