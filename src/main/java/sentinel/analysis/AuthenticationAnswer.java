package sentinel.analysis;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import sentinel.data.DatasetStore;
import sentinel.domain.Answer;
import sentinel.domain.CaseSnapshot;
import sentinel.domain.Event;
import sentinel.domain.Evidence;

/** Answers narrowly defined authentication questions from validated case evidence. */
final class AuthenticationAnswer {
    private static final String SCOPE_LIMIT = "The answer covers the accepted authentication records in the current case.";
    private static final Pattern LOGIN = Pattern.compile("\\b(?:logins?|sign[ -]?ins?|sign(?:ed)? in|authentication)\\b");
    private static final Pattern SUCCESS = Pattern.compile("\\b(?:success(?:ful(?:ly)?)?|succeeded)\\b");
    private static final Pattern FAILURE = Pattern.compile("\\b(?:fail(?:ed|ures?)?|unsuccessful)\\b");
    private static final Pattern COUNT = Pattern.compile("\\b(?:how many|count|number of)\\b");
    private static final Pattern TIME = Pattern.compile("\\b(?:when|time|timestamp)\\b");
    private static final Pattern SOURCE = Pattern.compile("\\b(?:source (?:ip(?: address)?|address)|ip address)\\b");
    private static final Pattern REFERENCED_LOGIN = Pattern.compile("\\b(?:that|this|the previous) (?:login|sign[ -]?in|event)\\b");
    private static final Pattern IDENTITY = Pattern.compile(
            "\\b(?:who (?:physically )?(?:typed|entered)) (?:the )?(?:credentials|password)\\b");

    private AuthenticationAnswer() { }

    static Optional<Answer> answer(DatasetStore store, CaseSnapshot snapshot, List<Evidence> evidence, String question) {
        boolean identity = IDENTITY.matcher(question).find();
        boolean countFailures = COUNT.matcher(question).find() && FAILURE.matcher(question).find()
                && !SUCCESS.matcher(question).find();
        boolean successfulLogin = LOGIN.matcher(question).find() && SUCCESS.matcher(question).find()
                && !FAILURE.matcher(question).find();
        boolean time = successfulLogin && TIME.matcher(question).find();
        boolean source = SOURCE.matcher(question).find();
        boolean followup = source && REFERENCED_LOGIN.matcher(question).find();
        if (!identity && !(countFailures && LOGIN.matcher(question).find())
                && !time && !(successfulLogin && source) && !followup) {
            return Optional.empty();
        }

        var logins = evidence.stream()
                .flatMap(item -> store.resolveEvent(item).stream()
                        .filter(RuleSeverityPolicy::login).map(event -> new Login(event, item.id())))
                .toList();
        if (logins.isEmpty()) return Optional.empty();

        if (identity) {
            return Optional.of(reply("The accepted authentication records do not identify who physically entered "
                    + "the credentials or establish whether the login attempts were automated.", logins));
        }
        if (countFailures) {
            var failures = logins.stream().filter(login -> "failure".equalsIgnoreCase(login.event().outcome())).toList();
            String text = failures.isEmpty() ? "No accepted login record is marked as failed."
                    : failures.size() == 1 ? "There is 1 failed login event in the accepted records."
                    : "There are " + failures.size() + " failed login events in the accepted records.";
            return Optional.of(reply(text, failures.isEmpty() ? logins : failures));
        }

        var candidates = followup ? referencedLogins(snapshot, logins) : logins.stream()
                .filter(login -> "success".equalsIgnoreCase(login.event().outcome())).toList();
        if (candidates.isEmpty() && followup) {
            return Optional.of(reply("Please specify which login record you mean.", logins));
        }
        if (candidates.isEmpty()) {
            return Optional.of(reply("The accepted records contain no login recorded as successful.", logins));
        }
        if (candidates.size() != 1) {
            return Optional.of(reply("The question could refer to more than one login. Please specify an event.", candidates));
        }
        Event event = candidates.get(0).event();
        String timestamp = "The successful login was recorded at " + event.timestamp() + ".";
        if (source) {
            String address = event.sourceIp();
            String text = address == null || address.isBlank() ? "The selected login has no recorded source IP."
                    : "The recorded source IP for this login is " + address + ".";
            return Optional.of(reply(time ? timestamp + " " + text : text, candidates));
        }
        return Optional.of(reply(timestamp, candidates));
    }

    private static List<Login> referencedLogins(CaseSnapshot snapshot, List<Login> logins) {
        var history = snapshot.conversation();
        if (history.isEmpty() || history.get(history.size() - 1).answer() == null) return List.of();
        var citations = history.get(history.size() - 1).answer().evidenceIds();
        return logins.stream().filter(login -> citations.contains(login.evidenceId())).toList();
    }

    private static Answer reply(String text, List<Login> supportingRecords) {
        var references = supportingRecords.stream().map(Login::evidenceId).limit(24).toList();
        var limitations = supportingRecords.size() > references.size()
                ? List.of(SCOPE_LIMIT, "Citations show the first 24 supporting records.") : List.of(SCOPE_LIMIT);
        return new Answer(text, references, limitations);
    }

    private record Login(Event event, UUID evidenceId) { }
}
