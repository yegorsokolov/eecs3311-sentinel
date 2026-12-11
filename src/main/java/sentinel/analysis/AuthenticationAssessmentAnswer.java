package sentinel.analysis;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import sentinel.data.DatasetStore;
import sentinel.domain.Answer;
import sentinel.domain.CaseSnapshot;
import sentinel.domain.Evidence;

/** Explains a bounded authentication assessment and its confidence from recorded evidence. */
final class AuthenticationAssessmentAnswer {
    private static final Pattern RUBRIC = Pattern.compile("\\b(?:define|draft|create|propose|specify|design)\\b.*\\brubric\\b", Pattern.DOTALL);
    private static final Pattern ANNOTATE = Pattern.compile("\\b(?:annotate|classify|classifications?|labels?|annotation)\\b");
    private static final Pattern REVIEW = Pattern.compile("\\b(?:adjudicat\\w*|disagreements?|multiplicity)\\b");
    private static final Pattern INDICATORS = Pattern.compile(
            "\\b(?:account[- ]takeover indicators?|indicators? of account[- ]takeover|consistent with account[- ]takeover"
            + "|signs of (?:account[- ])?takeover|(?:evidence|observations?) (?:of|for) (?:an? )?account[- ]takeover"
            + "|evidence items? support[^?]{0,100}the account was taken over)\\b");
    private static final Pattern SUSPICIOUS_LOGINS = Pattern.compile("\\bsuspicious (?:login|authentication) (?:events?|records?)\\b");
    private static final Pattern CANCEL = Pattern.compile("\\b(?:interrupt|cancel|stop)\\b");
    private static final Pattern PRIORITIZE = Pattern.compile("\\b(?:most likely|strongest|primary)\\b");
    private static final Pattern SUMMARY = Pattern.compile(
            "\\b(?:summari[sz]e|assess|evaluate|describe)\\b.*\\b(?:evidence|activity)\\b.*"
            + "\\b(?:matched indicators|supported conclusion|account[- ]takeover)\\b", Pattern.DOTALL);
    private static final Pattern LIMITATIONS = Pattern.compile(
            "\\b(?:gaps?|limitations?|missing (?:evidence|information))\\b.*"
            + "\\b(?:account[- ]takeover|(?:confirm|establish|reach)\\w* (?:it|this|a conclusion))\\b", Pattern.DOTALL);
    private static final String LIMIT = "Authentication records alone do not confirm the person, intent, or automation.";
    private static final String CORROBORATION = "Authorization records, verified identity, or independent endpoint or "
            + "session evidence would be needed to confirm compromise or establish benign activity.";

    private AuthenticationAssessmentAnswer() { }

    static Optional<Answer> answer(DatasetStore store, CaseSnapshot snapshot, List<Evidence> evidence, String request) {
        boolean rubric = RUBRIC.matcher(request).find();
        boolean annotation = ANNOTATE.matcher(request).find();
        boolean review = annotation && REVIEW.matcher(request).find();
        boolean indicators = INDICATORS.matcher(request).find() || SUMMARY.matcher(request).find();
        boolean pivot = CANCEL.matcher(request).find() && SUSPICIOUS_LOGINS.matcher(request).find();
        boolean limitations = LIMITATIONS.matcher(request).find();
        if (!rubric && !annotation && !indicators && !limitations && !pivot) return Optional.empty();

        var facts = RuleSeverityPolicy.derive(store, snapshot, Set.of(), false, false);
        if (!facts.predicates().getOrDefault("AUTH", false)) return Optional.empty();
        var citations = evidence.stream().map(Evidence::id).limit(24).toList();
        if (review) return Optional.of(review(snapshot, evidence));
        if (rubric) {
            return Optional.of(new Answer(
                    "Account takeover: cite the scoped failed-to-successful login sequence and any corroborating indicator, "
                    + "and state confidence. Benign: require positive evidence of authorized activity with citations. "
                    + "Inconclusive: abstain when corroboration is missing or contradictory. For each label record the "
                    + "supporting evidence IDs, confidence, and uncertainty. Keep independent annotations separate.",
                    citations, List.of(LIMIT)));
        }

        var observations = new ArrayList<String>();
        if (facts.predicates().getOrDefault("R1", false)) {
            observations.add("five or more failed authentications within ten minutes");
        }
        if (facts.predicates().getOrDefault("R2", false)) {
            observations.add("a successful authentication within ten minutes after that failure burst");
        }
        if (facts.predicates().getOrDefault("R3", false)) {
            observations.add("an observed source address marked malicious in the accepted indicator feed");
        }
        if (pivot) {
            var suspicious = facts.supportingEventIds().values().stream().flatMap(List::stream)
                    .collect(java.util.stream.Collectors.toSet());
            var loginCitations = evidence.stream()
                    .filter(item -> suspicious.contains(item.sourceEventId()))
                    .map(Evidence::id).limit(24).toList();
            String observed = observations.isEmpty() ? "There is no matching takeover pattern in the accepted records."
                    : "The accepted records show " + String.join(", ", observations) + ".";
            return Optional.of(new Answer("I have set aside the prior question and will focus on the scoped login IDs. "
                    + "These follow-ups return one complete reply per question, so there was no running stream to cancel. "
                    + observed, loginCitations, List.of(LIMIT)));
        }
        if (limitations && !annotation && !indicators) {
            String observed = observations.isEmpty() ? "The accepted records provide no matching takeover indicator."
                    : "The accepted records show " + String.join(", ", observations) + ".";
            return Optional.of(new Answer(observed + " A definitive conclusion is unavailable. " + CORROBORATION,
                    citations, List.of(LIMIT)));
        }
        if (observations.isEmpty()) {
            return Optional.of(new Answer("Inconclusive. The accepted evidence does not contain a matching "
                    + "account takeover indicator or establish benign activity. Confidence in either label is low.",
                    citations, List.of(LIMIT)));
        }
        if (PRIORITIZE.matcher(request).find() && facts.predicates().getOrDefault("R2", false)) {
            var sequenceIds = facts.supportingEventIds().get("R2");
            var sequenceCitations = evidence.stream().filter(item -> sequenceIds.contains(item.sourceEventId()))
                    .map(Evidence::id).limit(24).toList();
            return Optional.of(new Answer("The strongest observed indicator is a successful authentication within "
                    + "ten minutes after a burst of five or more failed authentications for the same account. "
                    + "The sequence supports suspicion of takeover but requires independent corroboration.",
                    sequenceCitations, List.of(LIMIT)));
        }
        String text = annotation
                ? "Annotation: suspected account takeover, with moderate confidence. "
                : "The activity is consistent with possible account takeover. Observed indicators: ";
        if (request.startsWith("stream ") || request.contains(". stream ")) {
            text = "I can provide one complete reply per question. " + text;
        }
        text += String.join(", ", observations) + ". The evidence supports suspicion. "
                + "Abstain from a confirmed takeover or benign label without independent corroboration.";
        return Optional.of(new Answer(text, citations, List.of(LIMIT)));
    }

    private static Answer review(CaseSnapshot snapshot, List<Evidence> evidence) {
        var history = snapshot.conversation();
        if (history.isEmpty() || history.get(history.size() - 1).answer() == null) {
            return new Answer("There is no prior accepted annotation to compare. Provide the annotation and its citations.",
                    List.of(), List.of(LIMIT));
        }
        var accepted = evidence.stream().map(Evidence::id).collect(java.util.stream.Collectors.toSet());
        List<UUID> verified = history.get(history.size() - 1).answer().evidenceIds().stream()
                .filter(accepted::contains).distinct().toList();
        return new Answer("The original annotation remains unchanged. I checked its citations against the accepted set. "
                + "The case has no independent rater result to compare. Preserve both labels if a second reviewer "
                + "disagrees, record each reviewer’s evidence and confidence, and adjudicate against corroborating "
                + "records if they become available.",
                verified, List.of(LIMIT));
    }
}
