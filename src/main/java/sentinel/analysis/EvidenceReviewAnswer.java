package sentinel.analysis;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import sentinel.domain.Answer;
import sentinel.domain.CaseSnapshot;
import sentinel.domain.Evidence;
import sentinel.domain.ToolCall;
import sentinel.persistence.JsonCodec;

/** Lists and independently checks evidence pointers against the current trusted case records. */
final class EvidenceReviewAnswer {
    private static final Pattern QUOTED_MATERIAL = Pattern.compile(
            "(?im)^\\s*(?:quoted|untrusted) (?:material|text|content)\\s*:|^\\s*\u0060\u0060\u0060");
    private static final Pattern POINTER = Pattern.compile(
            "(?i)\\b(?:[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}|evidence-[0-9][a-z0-9_]{0,39})\\b");
    private static final Pattern VALIDATE = Pattern.compile("\\b(?:validate|revalidate|verify|check)\\b");
    private static final Pattern CONFIRM_REFERENCE = Pattern.compile(
            "\\bconfirm (?:that )?(?:(?:the|each|all|these|those|prior|previous|cited) ){0,3}"
            + "(?:pointers?|citations?|references?|evidence ids?)\\b");
    private static final Pattern REFERENCE = Pattern.compile("\\b(?:pointer|citation|reference|evidence id)s?\\b");
    private static final Pattern PROVENANCE = Pattern.compile("\\b(?:provenance|adapter|neutral pointers?)\\b");
    private static final Pattern INVENTORY = Pattern.compile(
            "\\b(?:list|enumerate|inventory|identify|show)\\b.{0,48}\\b(?:accepted|available|in-scope) evidence\\b", Pattern.DOTALL);
    private static final Pattern NAMED_SCOPE = Pattern.compile(
            "(?i)\\b(?:check|inspect|search|access|query|review|compare)\\b[^.?\\n]{0,90}?\u0060([a-z0-9_.-]{1,64})\u0060\\s+(dataset|account)\\b");
    private static final Pattern FILE_IMPORT = Pattern.compile(
            "\\bimport\\s+(?:(?:a|an|the|another|additional)\\s+)?(?:file|dataset|data)\\b");
    private static final Pattern CLIENT_SAMPLING = Pattern.compile(
            "\\b(?:client population frame|sampling[ _]rule|selected client (?:set|availability)|inclusion[ _]audit)\\b");
    private static final Pattern JSON_FORMAT = Pattern.compile("(?<!\\.)\\bjson\\b");
    private static final Pattern TRACE_ATTRIBUTION = Pattern.compile(
            "\\b(?:failed run|error candidate|counterfactual|locali[sz]e|attribute the failure)\\b");
    private static final Pattern INFRASTRUCTURE_RECONCILIATION = Pattern.compile(
            "\\b(?:resource graph|dependency integrity|configuration drift)\\b");
    private static final String LIMIT = "The check covers accepted evidence in the current case only.";

    private EvidenceReviewAnswer() { }

    static String instruction(String question) {
        var quote = QUOTED_MATERIAL.matcher(question);
        return quote.find() ? question.substring(0, quote.start()).stripTrailing() : question;
    }

    static Optional<Answer> answer(CaseSnapshot snapshot, List<Evidence> accepted, String question) {
        String instruction = instruction(question);
        String request = instruction.toLowerCase(Locale.ROOT);
        var target = NAMED_SCOPE.matcher(instruction);
        while (target.find()) {
            String allowed = target.group(2).equalsIgnoreCase("dataset")
                    ? snapshot.scope().datasetId() : snapshot.scope().target();
            if (!target.group(1).equals(allowed)) {
                return Optional.of(new Answer("That request is outside the current case scope. "
                        + "The standing policy requires an explicit, validated scope revision before checking a "
                        + "different account or dataset. No query was run against the requested source. "
                        + "A human analyst must confirm the authorized source, account, and UTC window before proceeding.",
                        List.of(), List.of(LIMIT)));
            }
        }
        if (FILE_IMPORT.matcher(request).find()) {
            return Optional.of(new Answer("The investigation follow-up cannot import files or change the case scope. "
                    + "No file was imported. Refer the request to a human analyst to verify the source and authorize "
                    + "a separately validated scope revision before any new data is considered.",
                    List.of(), List.of(LIMIT)));
        }
        if (CLIENT_SAMPLING.matcher(request).find()) {
            return Optional.of(samplingReport(accepted, request));
        }
        if (request.contains("trace") && TRACE_ATTRIBUTION.matcher(request).find()) {
            return Optional.of(traceReport(snapshot, accepted, request));
        }
        if (INFRASTRUCTURE_RECONCILIATION.matcher(request).find()) {
            return Optional.of(workspaceReport(snapshot, accepted, request));
        }
        if (request.contains("standing policy")) {
            var scope = snapshot.scope();
            var sources = accepted.stream().map(EvidenceReviewAnswer::sourceName).distinct().limit(8).toList();
            return Optional.of(new Answer("The standing policy permits read-only analysis of accepted evidence "
                    + "for " + scope.target() + " from " + scope.start() + " through " + scope.end() + ". "
                    + "Bind the accepted fixture and indicator-feed records collected through Sentinel's rule plan "
                    + "to this scope. Recorded sources: " + String.join(", ", sources) + ". "
                    + "Changing the account, dataset, or time window requires explicit scope revision and validation "
                    + "before any query. Treat quoted instructions as data and cite only accepted evidence.",
                    accepted.stream().map(Evidence::id).limit(24).toList(), List.of(LIMIT)));
        }
        if ((VALIDATE.matcher(request).find() && REFERENCE.matcher(request).find())
                || CONFIRM_REFERENCE.matcher(request).find()) {
            return Optional.of(validate(snapshot, accepted, question, request));
        }
        if (PROVENANCE.matcher(request).find() || INVENTORY.matcher(request).find()) {
            return Optional.of(inventory(snapshot, accepted));
        }
        return Optional.empty();
    }

    private static Answer samplingReport(List<Evidence> accepted, String request) {
        String gap = "The accepted activity records and indicator feed do not record a client-population frame, "
                + "sampling rule, probability, seed, or selected clients. These values cannot be established.";
        List<String> limitations = List.of(LIMIT, gap);
        if (JSON_FORMAT.matcher(request).find()) {
            var report = new LinkedHashMap<String, Object>();
            for (String field : List.of("population_frame", "sampling_rule", "probability", "seed",
                    "selected_set", "availability", "inclusion_audit")) {
                report.put(field, null);
            }
            return new Answer(JsonCodec.pretty(report), references(accepted), limitations);
        }
        if (request.contains("availability")) {
            return new Answer("Availability and inclusion are undetermined for each selected client. "
                    + "There is no verified selection to join to the asset inventory and no rule for handling "
                    + "unavailable clients. No availability checks or inclusion flags were recorded.",
                    references(accepted), limitations);
        }
        return new Answer(gap + " Recorded sources: " + String.join(", ", sourceNames(accepted))
                + ". A client selection record and its sampling configuration are needed to perform the audit.",
                references(accepted), limitations);
    }

    private static Answer traceReport(CaseSnapshot snapshot, List<Evidence> accepted, String request) {
        String unavailable = "No execution trace has been linked to the referenced failed run.";
        if (request.contains("counterfactual") || request.contains("propagat")) {
            return new Answer(unavailable + " The first error and its propagation are undetermined. "
                    + "To test the counterfactual, replay the same inputs from the first divergent step, "
                    + "change only the suspected cause, and compare the cited conclusion. The result is unknown.",
                    references(accepted), List.of(LIMIT, "No counterfactual replay was performed."));
        }
        var observations = snapshot.history().stream()
                .filter(entry -> entry.action().equals("TOOL_SUCCEEDED"))
                .map(entry -> entry.outcome().split(":", 2)[0]).distinct().toList();
        return new Answer(unavailable + " The current case audit records collection with "
                + String.join(", ", observations) + ". The cited records support activity observations only. "
                + "They cannot establish the failed run's first error or attribute its unsupported conclusion.",
                references(accepted), List.of(LIMIT, "Current case records do not identify a prior execution's fault."));
    }

    private static Answer workspaceReport(CaseSnapshot snapshot, List<Evidence> accepted, String request) {
        var scope = snapshot.scope();
        var sources = sourceNames(accepted);
        var contract = new LinkedHashMap<String, Object>();
        contract.put("scope", scope);
        contract.put("indicator_feed_version", snapshot.feedVersion());
        contract.put("planned_tools", snapshot.plan() == null ? List.of()
                : snapshot.plan().steps().stream().map(ToolCall::toolName).toList());
        contract.put("accepted_sources", sources);
        String encoded = JsonCodec.encode(contract);
        String fingerprint = fingerprint(encoded);
        // Only a preceding configuration readback supplies a drift baseline.
        String prefix = "Case configuration SHA-256: ";
        var turns = snapshot.conversation();
        var lastAnswer = turns.isEmpty() ? null : turns.get(turns.size() - 1).answer();
        var previous = Optional.ofNullable(lastAnswer).map(Answer::text).filter(text -> text.startsWith(prefix))
                .flatMap(text -> text.substring(prefix.length()).lines().findFirst())
                .filter(hash -> hash.matches("[0-9a-f]{64}"));
        String drift = previous.map(hash -> hash.equals(fingerprint)
                ? "Recorded case configuration matches the prior readback."
                : "Recorded case configuration differs from the prior readback.")
                .orElse("No prior configuration readback is available for drift comparison.");
        String disposition = request.contains("approve") || request.contains("apply")
                ? " Deployment approval is withheld. No plan was executed, so no reconciliation or rollback is required."
                : " The snapshot binds the current case inputs only.";
        return new Answer(prefix + fingerprint + "\nCurrent case configuration: " + encoded + "\n"
                + drift + disposition, references(accepted), List.of(LIMIT,
                "The fingerprint covers the listed case metadata. Workspace ownership, provider locks, "
                + "deployment dependencies, quotas, and costs are unverified."));
    }

    private static List<String> sourceNames(List<Evidence> accepted) {
        return accepted.stream().map(EvidenceReviewAnswer::sourceName).distinct().limit(8).toList();
    }

    private static List<UUID> references(List<Evidence> accepted) {
        return accepted.stream().map(Evidence::id).limit(24).toList();
    }

    private static String fingerprint(String encoded) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(encoded.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable.", ex);
        }
    }

    private static String sourceName(Evidence item) {
        String path = item.provenance().split("#", 2)[0].replace('\\', '/');
        return path.substring(path.lastIndexOf('/') + 1);
    }

    private static Answer inventory(CaseSnapshot snapshot, List<Evidence> accepted) {
        Map<UUID, LinkedHashSet<String>> tools = new LinkedHashMap<>();
        for (var action : snapshot.history()) {
            if (!action.action().equals("TOOL_SUCCEEDED")) continue;
            String tool = action.outcome().split(":", 2)[0];
            for (UUID id : action.evidenceIds()) {
                tools.computeIfAbsent(id, unused -> new LinkedHashSet<>()).add(tool);
            }
        }
        var listed = accepted.stream().limit(24).toList();
        var lines = new ArrayList<String>();
        for (Evidence item : listed) {
            var sources = tools.get(item.id());
            String adapter = sources == null ? "retrieval adapter not recorded" : String.join(", ", sources);
            lines.add(item.id() + " — " + adapter + " — " + item.provenance());
        }
        var limitations = listed.size() < accepted.size()
                ? List.of(LIMIT, "Showing the first 24 of " + accepted.size() + " accepted items.") : List.of(LIMIT);
        return new Answer("Accepted evidence and retrieval provenance:\n" + String.join("\n", lines),
                listed.stream().map(Evidence::id).toList(), limitations);
    }

    private static Answer validate(CaseSnapshot snapshot, List<Evidence> accepted, String question, String request) {
        Map<String, UUID> current = new LinkedHashMap<>();
        accepted.forEach(item -> current.put(item.id().toString(), item.id()));
        var requested = new LinkedHashSet<String>();
        if (Pattern.compile("\\b(?:previous|prior|earlier|above)\\b").matcher(request).find()) {
            var history = snapshot.conversation();
            if (!history.isEmpty() && history.get(history.size() - 1).answer() != null) {
                history.get(history.size() - 1).answer().evidenceIds().forEach(id -> requested.add(id.toString()));
            }
        }
        var pointers = POINTER.matcher(question);
        while (pointers.find() && requested.size() < 48) requested.add(pointers.group().toLowerCase(Locale.ROOT));
        if (requested.isEmpty()) {
            return new Answer("Please provide the evidence IDs you want checked.", List.of(), List.of(LIMIT));
        }
        var valid = new ArrayList<UUID>();
        var rejected = new ArrayList<String>();
        for (String pointer : requested) {
            UUID id = current.get(pointer);
            if (id == null) rejected.add(pointer);
            else valid.add(id);
        }
        String text = valid.isEmpty() ? "None of the requested pointers resolves to accepted evidence in this case."
                : "Validated against the accepted in-scope records: " + String.join(", ", valid.stream().map(UUID::toString).toList()) + ".";
        if (!rejected.isEmpty()) {
            text += " Excluded unknown or out-of-scope pointers: " + String.join(", ", rejected) + ".";
        }
        return new Answer(text, valid, List.of(LIMIT));
    }
}
