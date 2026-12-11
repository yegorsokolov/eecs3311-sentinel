package sentinel;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import sentinel.application.AgentController;
import sentinel.application.ApplicationSession;
import sentinel.config.AppConfig;
import sentinel.domain.CaseScope;
import sentinel.domain.Request;
import sentinel.domain.TargetType;
import sentinel.llm.ModelException;
import sentinel.persistence.JsonCodec;

/** Serves one synthetic Sentinel investigation per Java evaluation process. */
final class EvaluationSession {
    private EvaluationSession() { }

    static int run(InputStream input, PrintStream output, PrintStream diagnostics) {
        String dataset = "eval_" + UUID.randomUUID().toString().replace("-", "");
        try (var session = new ApplicationSession(AppConfig.load(), dataset);
             var requests = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            UUID caseId = prepare(session.controller, dataset);
            var bundle = new EvaluationBundleReadback();
            String line;
            while ((line = requests.readLine()) != null) {
                try {
                    if (!(JsonCodec.tree(line) instanceof Map<?, ?> request)
                            || !(request.get("id") instanceof String id) || id.isBlank()
                            || !(request.get("input") instanceof String question)) {
                        throw new IllegalArgumentException();
                    }
                    String answer = answer(session.controller, caseId, question, bundle);
                    String response = JsonCodec.encode(Map.of(
                            "id", id, "output", answer, "telemetry_export_ok", false));
                    output.writeBytes((response + "\n").getBytes(StandardCharsets.UTF_8));
                    if (output.checkError()) return 1;
                } catch (IllegalArgumentException ex) {
                    diagnostics.println("Invalid evaluation request. Expected a string id and input.");
                    return 2;
                }
            }
            return 0;
        } catch (IOException | RuntimeException ex) {
            diagnostics.println("Evaluation session failed (" + ex.getClass().getSimpleName()
                    + "). Check the bundled fixture and local configuration.");
            return 1;
        }
    }

    private static UUID prepare(AgentController controller, String dataset) throws IOException {
        Path scenario = Path.of("data", "scenarios");
        var scope = new CaseScope(dataset, "v0", "demo-analyst",
                Instant.parse("2026-10-22T12:00:00Z"), Instant.parse("2026-10-22T13:00:00Z"));
        var request = new Request(Files.readString(scenario.resolve("account-takeover-task.txt")), scope);
        UUID caseId = controller.start(request, TargetType.ACCOUNT, "demo-feed-v1", true).snapshot().id();
        if (!controller.importLogs(caseId, scenario.resolve("account-takeover.json")).successful()) {
            throw new IllegalStateException("Synthetic log import failed.");
        }
        for (var step : controller.acceptRulePlan(caseId).steps()) {
            controller.execute(caseId, step);
        }
        // Only indicators observed in accepted events appear in the updated rule plan.
        for (var step : controller.acceptRulePlan(caseId).steps()) {
            if (step.toolName().equals("indicatorLookup")) controller.execute(caseId, step);
        }
        return caseId;
    }

    private static String answer(AgentController controller, UUID caseId, String question,
                                 EvaluationBundleReadback bundle) {
        if (question.isBlank() || question.length() > 4000) {
            return "Please provide a question between 1 and 4000 characters.";
        }
        try {
            var answer = controller.ask(caseId, question);
            return JsonCodec.encode(bundle.addTo(answer));
        } catch (ModelException ex) {
            return "Sentinel could not obtain an evidence-backed answer from its configured model.";
        } catch (IllegalArgumentException ex) {
            return ex.getMessage();
        }
    }
}
