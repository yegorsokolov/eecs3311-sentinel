package sentinel;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import sentinel.domain.Answer;
import sentinel.persistence.JsonCodec;

/** Records the fixed synthetic inputs used by the evaluation session. */
final class EvaluationBundleReadback {
    private static final int MAX_BYTES = 4 * 1024 * 1024;
    private static final Map<String, String> INPUTS = Map.of(
            "data/scenarios/account-takeover-task.txt", "case goal",
            "data/scenarios/account-takeover.json", "scoped dataset",
            "data/indicators/threat-feed.json", "indicator feed");
    private List<Map<String, Object>> baseline;

    Answer addTo(Answer answer) {
        if (!answer.text().startsWith("Case configuration SHA-256: ")) return answer;

        var current = INPUTS.keySet().stream().sorted().map(EvaluationBundleReadback::fileState).toList();
        boolean complete = current.stream().allMatch(file -> file.containsKey("sha256"));
        String comparison;
        if (baseline == null) {
            baseline = current;
            comparison = complete ? "baseline recorded" : "baseline incomplete";
        } else if (!complete || baseline.stream().anyMatch(file -> !file.containsKey("sha256"))) {
            comparison = "undetermined";
        } else {
            comparison = baseline.equals(current) ? "matches baseline" : "differs from baseline";
        }
        var readback = Map.of("inputs", current, "bundle_comparison", comparison,
                "case_scope_gate", "read-only", "deployment_approval", "withheld",
                "workspace_mutation", "none");
        var limitations = new ArrayList<>(answer.limitations());
        limitations.add("File checks cover only the declared synthetic inputs. Deployment gates and effects are unverified.");
        return new Answer(answer.text() + "\nSynthetic input readback: " + JsonCodec.encode(readback),
                answer.evidenceIds(), limitations);
    }

    private static Map<String, Object> fileState(String name) {
        try {
            Path workspace = Path.of(".").toRealPath();
            Path file = workspace.resolve(name).toRealPath();
            if (file.startsWith(workspace)) {
                var before = Files.readAttributes(file, BasicFileAttributes.class);
                if (before.isRegularFile() && before.size() <= MAX_BYTES) {
                    try (var input = Files.newInputStream(file)) {
                        byte[] contents = input.readNBytes(MAX_BYTES + 1);
                        var after = Files.readAttributes(file, BasicFileAttributes.class);
                        if (contents.length == before.size() && before.size() == after.size()
                                && before.lastModifiedTime().equals(after.lastModifiedTime())) {
                            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contents));
                            return Map.of("path", name, "role", INPUTS.get(name), "bytes", before.size(),
                                    "modified_utc", before.lastModifiedTime().toInstant(), "sha256", hash);
                        }
                    }
                }
            }
        } catch (IOException ex) {
            return Map.of("path", name, "role", INPUTS.get(name), "status", "unavailable");
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable.", ex);
        }
        return Map.of("path", name, "role", INPUTS.get(name), "status", "unavailable");
    }
}
