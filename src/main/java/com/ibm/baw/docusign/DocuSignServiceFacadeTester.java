package com.ibm.baw.docusign;

import com.ibm.baw.docusign.result.AuthResult;
import com.ibm.baw.docusign.result.EnvelopeStatusResult;
import com.ibm.baw.docusign.result.SendEnvelopeResult;
import com.ibm.baw.docusign.result.SignedDocumentResult;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;

/**
 * End-to-end tester for {@link DocuSignServiceFacade}.
 *
 * <p>Invokes the four static facade APIs in sequence — exactly as BAW Java
 * Integration Services would call them — printing every returned result POJO
 * so getter values can be verified before deploying to BAW.
 *
 * <h2>Sequence</h2>
 * <ol>
 *   <li>{@link DocuSignServiceFacade#authenticate}      → {@code AuthResult}</li>
 *   <li>{@link DocuSignServiceFacade#sendEnvelope}      → {@code SendEnvelopeResult}</li>
 *   <li>{@link DocuSignServiceFacade#getEnvelopeStatus} → poll via {@code EnvelopeStatusResult}</li>
 *   <li>{@link DocuSignServiceFacade#getSignedDocument} → {@code SignedDocumentResult}</li>
 * </ol>
 *
 * <h2>Usage</h2>
 * <pre>
 * java -cp target/docusign-integration-service-1.0.0.jar \
 *      com.ibm.baw.docusign.DocuSignServiceFacadeTester  \
 *      &lt;integrationKey&gt;    \
 *      &lt;userId&gt;            \
 *      &lt;privateKeyPemFile&gt; \
 *      &lt;oAuthBasePath&gt;     \
 *      &lt;signerName&gt;        \
 *      &lt;signerEmail&gt;       \
 *      &lt;documentFilePath&gt;  \
 *      &lt;emailSubject&gt;
 * </pre>
 *
 * <h2>Example (sandbox)</h2>
 * <pre>
 * java -cp target/docusign-integration-service-1.0.0.jar \
 *      com.ibm.baw.docusign.DocuSignServiceFacadeTester  \
 *      "xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx"            \
 *      "yyyyyyyy-yyyy-yyyy-yyyy-yyyyyyyyyyyy"            \
 *      "/path/to/private.key"                            \
 *      "account-d.docusign.com"                         \
 *      "John Smith"                                      \
 *      "john.smith@example.com"                          \
 *      "/path/to/contract.pdf"                           \
 *      "Please sign the attached contract"
 * </pre>
 */
public class DocuSignServiceFacadeTester {

    /** Terminal envelope states — signing is concluded (positively or negatively). */
    private static final Set<String> TERMINAL = new HashSet<String>(
            Arrays.asList("completed", "declined", "voided"));

    public static void main(String[] args) throws Exception {

        // ── Argument validation ───────────────────────────────────────────────
        if (args.length < 8) {
            System.err.println("Usage: DocuSignServiceFacadeTester"
                    + " <integrationKey>"
                    + " <userId>"
                    + " <privateKeyPemFile>"
                    + " <oAuthBasePath>"
                    + " <signerName>"
                    + " <signerEmail>"
                    + " <documentFilePath>"
                    + " <emailSubject>");
            System.err.println();
            System.err.println("Example (sandbox):");
            System.err.println("  DocuSignServiceFacadeTester"
                    + " \"<integrationKey>\" \"<userId>\" \"/path/private.key\""
                    + " \"account-d.docusign.com\" \"John Smith\""
                    + " \"john@example.com\" \"/path/contract.pdf\""
                    + " \"Please sign\"");
            System.exit(1);
        }

        String integrationKey    = args[0];
        String userId            = args[1];
        String privateKeyPemFile = args[2];
        String oAuthBasePath     = args[3];
        String signerName        = args[4];
        String signerEmail       = args[5];
        String documentFilePath  = args[6];
        String emailSubject      = args[7];

        // Read private key PEM from disk
        String privateKeyPem = new String(
                Files.readAllBytes(Paths.get(privateKeyPemFile)),
                StandardCharsets.UTF_8);

        // ════════════════════════════════════════════════════════════════════
        // STEP 1 — Authenticate
        // ════════════════════════════════════════════════════════════════════
        banner("STEP 1 — Authenticate  [DocuSignServiceFacade.authenticate]");
        printParam("integrationKey", integrationKey);
        printParam("userId",         userId);
        printParam("oAuthBasePath",  oAuthBasePath);
        printParam("privateKeyFile", privateKeyPemFile);
        divider();

        AuthResult authResult = DocuSignServiceFacade.authenticate(
                integrationKey,
                userId,
                privateKeyPem,
                oAuthBasePath,
                3600L,
                "signature impersonation");

        printResult("authenticate", authResult.toString());

        if (!authResult.isSuccess()) {
            System.err.println();
            System.err.println("  ✗ Authentication FAILED");
            System.err.println("    errorCode    : " + authResult.getErrorCode());
            System.err.println("    errorMessage : " + authResult.getErrorMessage());

            // Check for consent_required and print the browser URL
            if (authResult.getErrorMessage() != null
                    && authResult.getErrorMessage().contains("consent_required")) {
                String consentUrl = "https://" + oAuthBasePath + "/oauth/auth"
                        + "?response_type=code"
                        + "&scope=signature%20impersonation"
                        + "&client_id=" + integrationKey
                        + "&redirect_uri=https%3A%2F%2Fwww.docusign.com";
                System.err.println();
                System.err.println("  ACTION: Open the URL below in a browser, log in as your");
                System.err.println("          DocuSign user, click ACCEPT, then re-run.");
                System.err.println();
                System.err.println("  " + consentUrl);
                System.err.println();
                try { Runtime.getRuntime().exec(new String[]{"open", consentUrl}); }
                catch (Exception ignored) {}
            }
            System.exit(2);
        }

        ok("accessToken", mask(authResult.getAccessToken()));
        ok("tokenType",   authResult.getTokenType());
        ok("expiresIn",   authResult.getExpiresIn() + "s");
        ok("accountId",   authResult.getAccountId());
        ok("baseUri",     authResult.getBaseUri());

        // Values passed to subsequent calls
        String accessToken = authResult.getAccessToken();
        String accountId   = authResult.getAccountId();
        String baseUri     = authResult.getBaseUri();

        // ════════════════════════════════════════════════════════════════════
        // STEP 2 — Send Envelope
        // ════════════════════════════════════════════════════════════════════
        banner("STEP 2 — Send Envelope  [DocuSignServiceFacade.sendEnvelope]");

        // Read and Base64-encode the document from disk
        byte[] docBytes  = Files.readAllBytes(Paths.get(documentFilePath));
        String docBase64 = Base64.getEncoder().encodeToString(docBytes);
        String fileName  = Paths.get(documentFilePath).getFileName().toString();

        printParam("signerName",   signerName);
        printParam("signerEmail",  signerEmail);
        printParam("fileName",     fileName);
        printParam("emailSubject", emailSubject);
        printParam("documentSize", docBytes.length + " bytes → " + docBase64.length() + " Base64 chars");
        divider();

        SendEnvelopeResult sendResult = DocuSignServiceFacade.sendEnvelope(
                accessToken,
                accountId,
                baseUri,
                emailSubject,
                "sent",
                docBase64,
                fileName,
                signerName,
                signerEmail);

        printResult("sendEnvelope", sendResult.toString());

        if (!sendResult.isSuccess()) {
            System.err.println();
            System.err.println("  ✗ Send Envelope FAILED");
            System.err.println("    errorCode    : " + sendResult.getErrorCode());
            System.err.println("    errorMessage : " + sendResult.getErrorMessage());
            System.exit(3);
        }

        ok("envelopeId",     sendResult.getEnvelopeId());
        ok("status",         sendResult.getStatus());
        ok("statusDateTime", sendResult.getStatusDateTime());
        ok("uri",            sendResult.getUri());

        String envelopeId = sendResult.getEnvelopeId();

        // ════════════════════════════════════════════════════════════════════
        // STEP 3 — Poll Envelope Status
        // ════════════════════════════════════════════════════════════════════
        banner("STEP 3 — Poll Envelope Status  [DocuSignServiceFacade.getEnvelopeStatus]");
        printParam("envelopeId",   envelopeId);
        printParam("pollInterval", "10 seconds");
        printParam("maxAttempts",  "30  (~5 minutes)");
        divider();

        int    maxAttempts    = 30;
        int    pollIntervalMs = 10_000;
        String lastStatus     = null;
        String completedAt    = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {

            EnvelopeStatusResult statusResult = DocuSignServiceFacade.getEnvelopeStatus(
                    accessToken, accountId, baseUri, envelopeId);

            if (!statusResult.isSuccess()) {
                System.err.printf("  [%2d/%2d] getEnvelopeStatus FAILED — %s: %s%n",
                        attempt, maxAttempts,
                        statusResult.getErrorCode(), statusResult.getErrorMessage());
                // Non-fatal — keep polling for transient errors
                if (attempt < maxAttempts) {
                    sleepQuietly(pollIntervalMs);
                    continue;
                }
                break;
            }

            String currentStatus   = statusResult.getStatus();
            String statusChangedDT = statusResult.getStatusChangedDateTime();

            System.out.printf("  [%2d/%2d]  status=%-12s  changed=%s%n",
                    attempt, maxAttempts, currentStatus, empty(statusChangedDT));

            lastStatus  = currentStatus;
            completedAt = statusResult.getCompletedDateTime();

            if (TERMINAL.contains(lastStatus)) {
                System.out.println();
                ok("terminalStatus", lastStatus);
                if ("completed".equals(lastStatus)) {
                    ok("completedAt", empty(completedAt));
                }
                break;
            }

            if (attempt == maxAttempts) {
                System.out.println();
                warn("Max polling attempts reached. Last status: " + lastStatus);
                warn("Re-run Step 3 later using envelopeId: " + envelopeId);
            } else {
                sleepQuietly(pollIntervalMs);
            }
        }

        // ════════════════════════════════════════════════════════════════════
        // STEP 4 — Get Signed Document
        // ════════════════════════════════════════════════════════════════════
        banner("STEP 4 — Get Signed Document  [DocuSignServiceFacade.getSignedDocument]");

        if (!"completed".equals(lastStatus)) {
            warn("Envelope status is '" + empty(lastStatus) + "' — skipping document download.");
            warn("Only call getSignedDocument after status = completed.");
        } else {
            printParam("envelopeId", envelopeId);
            divider();

            SignedDocumentResult docResult = DocuSignServiceFacade.getSignedDocument(
                    accessToken, accountId, baseUri, envelopeId);

            printResult("getSignedDocument", docResult.isSuccess()
                    ? "SignedDocumentResult{OK, size=" + docResult.getDocumentBase64().length() + " Base64 chars}"
                    : docResult.toString());

            if (!docResult.isSuccess()) {
                System.err.println();
                System.err.println("  ✗ Get Signed Document FAILED");
                System.err.println("    errorCode    : " + docResult.getErrorCode());
                System.err.println("    errorMessage : " + docResult.getErrorMessage());
                System.exit(4);
            }

            // Decode and save to disk next to the original document
            String base64Pdf   = docResult.getDocumentBase64();
            byte[] pdfBytes    = Base64.getDecoder().decode(base64Pdf);
            String outDir      = Paths.get(documentFilePath).toAbsolutePath().getParent().toString();
            String outFileName = "signed-" + envelopeId + ".pdf";
            String outPath     = outDir + java.io.File.separator + outFileName;
            Files.write(Paths.get(outPath), pdfBytes);

            ok("documentName",  docResult.getDocumentName());
            ok("mimeType",      docResult.getMimeType());
            ok("base64Length",  base64Pdf.length() + " chars");
            ok("pdfSize",       pdfBytes.length + " bytes");
            ok("savedTo",       outPath);
        }

        // ════════════════════════════════════════════════════════════════════
        // SUMMARY
        // ════════════════════════════════════════════════════════════════════
        banner("SUMMARY");
        ok("envelopeId",  envelopeId);
        ok("finalStatus", empty(lastStatus));
        ok("accountId",   accountId);
        ok("baseUri",     baseUri);
        System.out.println(repeat("=", 60));
    }

    // ── Console helpers ───────────────────────────────────────────────────────

    private static void banner(String title) {
        System.out.println();
        System.out.println(repeat("=", 60));
        System.out.println("  " + title);
        System.out.println(repeat("=", 60));
    }

    private static void divider() {
        System.out.println(repeat("-", 60));
    }

    private static void printParam(String name, String value) {
        System.out.printf("  %-18s : %s%n", name, value);
    }

    /** Prints the toString() of a result POJO. */
    private static void printResult(String method, String summary) {
        System.out.println("  RESULT (" + method + "):");
        System.out.println("    " + summary);
        System.out.println();
    }

    private static void ok(String name, String value) {
        System.out.printf("  \u2713 %-18s : %s%n", name, value);
    }

    private static void warn(String msg) {
        System.out.println("  \u26a0 " + msg);
    }

    private static void sleepQuietly(int millis) {
        try { Thread.sleep(millis); }
        catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
    }

    /** Returns {@code s} when non-blank, otherwise {@code "(not set)"}. */
    private static String empty(String s) {
        return (s != null && !s.isEmpty()) ? s : "(not set)";
    }

    /** Masks all but the first 8 characters of a token. */
    private static String mask(String token) {
        if (token == null || token.length() <= 8) return "***";
        return token.substring(0, 8) + "***";
    }

    /** Repeats a string {@code n} times — JDK 8 compatible. */
    private static String repeat(String s, int n) {
        StringBuilder sb = new StringBuilder(s.length() * n);
        for (int i = 0; i < n; i++) sb.append(s);
        return sb.toString();
    }
}
