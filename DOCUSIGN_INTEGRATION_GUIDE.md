# DocuSign Integration Service for IBM BAW

> Plain-Java 11 JAR · No Spring · No container runtime · Traditional WAS + CP4BA compatible

---

## Build

| Profile                  | Command                    | Output artifact       | When to use                                                                                                  |
| ------------------------ | -------------------------- | --------------------- | ------------------------------------------------------------------------------------------------------------ |
| **default (thin)** | `mvn package`            | `…-1.0.0-thin.jar` | Add this JAR_and_ the DocuSign SDK uber-jar to the BAW toolkit classpath separately.                       |
| **fat-jar**        | `mvn package -P fat-jar` | `…-1.0.0.jar`      | **Recommended.** Single JAR import — all runtime deps shaded in. Works on both traditional and CP4BA. |

---

## Project Structure

```
docusign-integration-service/
├── pom.xml                                         # thin + fat-jar profiles; no Spring
└── src/
    ├── main/java/com/ibm/baw/docusign/
    │   ├── exception/
    │   │   └── DocuSignException.java              # single unchecked exception type
    │   ├── model/
    │   │   ├── AuthRequest.java                    # in  – JWT auth
    │   │   ├── AuthResponse.java                   # out – JWT auth
    │   │   ├── DocumentInfo.java                   # in  – envelope document
    │   │   ├── RecipientInfo.java                  # in  – envelope recipient
    │   │   ├── SendEnvelopeRequest.java            # in  – send envelope
    │   │   ├── SendEnvelopeResponse.java           # out – send envelope
    │   │   ├── EnvelopeStatusRequest.java          # in  – status check
    │   │   ├── EnvelopeStatusResponse.java         # out – status check
    │   │   └── ApiErrorResponse.java               # error helper DTO
    │   └── service/
    │       ├── DocuSignService.java                # ★ SINGLE facade — import this in BAW
    │       ├── DocuSignAuthService.java            # JWT User Token Grant
    │       ├── DocuSignEnvelopeService.java        # create & send envelopes
    │       └── DocuSignStatusService.java          # get envelope status
    └── test/java/…/
        └── DocuSignServiceValidationTest.java      # validation guard-clause tests
```

---

## API Reference — `DocuSignService`

Import `com.ibm.baw.docusign.service.DocuSignService` in your BAW Java Integration.
Instantiate with `new DocuSignService()` — no IoC container needed.

### 1 · JWT Authentication

```java
AuthResponse authenticate(
    String integrationKey,
    String userId,
    String privateKeyPem,
    String oAuthBasePath,
    long   expiresInSeconds,
    String scopes)

// Object overload
AuthResponse authenticate(AuthRequest request)
```

| Parameter            | Type   | Description                                                                   |
| -------------------- | ------ | ----------------------------------------------------------------------------- |
| `integrationKey`   | String | DocuSign Integration Key (OAuth Client ID)                                    |
| `userId`           | String | DocuSign user GUID to impersonate                                             |
| `privateKeyPem`    | String | RSA private key, PEM format (pass from a BAW credential store)                |
| `oAuthBasePath`    | String | `account-d.docusign.com` (sandbox) · `account.docusign.com` (production) |
| `expiresInSeconds` | long   | Token lifetime ≤ 3600                                                        |
| `scopes`           | String | Space-separated, e.g.`"signature impersonation"`                            |

**Returns** `AuthResponse`: `accessToken`, `tokenType`, `expiresIn`, `accountId`, `baseUri`

---

### 2 · Send Envelope

```java
SendEnvelopeResponse sendEnvelope(
    String accessToken,
    String accountId,
    String baseUri,
    String emailSubject,
    String status,
    List<DocumentInfo>  documents,
    List<RecipientInfo> recipients)

// Object overload
SendEnvelopeResponse sendEnvelope(SendEnvelopeRequest request)
```

| Parameter        | Type                  | Description                                                                  |
| ---------------- | --------------------- | ---------------------------------------------------------------------------- |
| `accessToken`  | String                | From step 1`AuthResponse.accessToken`                                      |
| `accountId`    | String                | From step 1`AuthResponse.accountId`                                        |
| `baseUri`      | String                | From step 1`AuthResponse.baseUri`                                          |
| `emailSubject` | String                | Subject of the DocuSign notification email                                   |
| `status`       | String                | `"sent"` (dispatch now) · `"created"` (draft)                           |
| `documents`    | List\<DocumentInfo\>  | Each:`documentName`, `documentBase64`, `fileExtension`, `documentId` |
| `recipients`   | List\<RecipientInfo\> | Each:`name`, `email`, `recipientId`, `routingOrder`                  |

**Returns** `SendEnvelopeResponse`: `envelopeId`, `status`, `statusDateTime`, `uri`

---

### 3 · Check Envelope Status

```java
EnvelopeStatusResponse getEnvelopeStatus(
    String accessToken,
    String accountId,
    String baseUri,
    String envelopeId)

// Object overload
EnvelopeStatusResponse getEnvelopeStatus(EnvelopeStatusRequest request)
```

| Parameter       | Type   | Description |
| --------------- | ------ | ----------- |
| `accessToken` | String | From step 1 |
| `accountId`   | String | From step 1 |
| `baseUri`     | String | From step 1 |
| `envelopeId`  | String | From step 2 |

**Returns** `EnvelopeStatusResponse`: `status` (`created · sent · delivered · signed · completed · declined · voided`), timestamps, sender info.

---

## BAW Java Integration Snippet

```java
import com.ibm.baw.docusign.service.DocuSignService;
import com.ibm.baw.docusign.model.*;
import java.util.*;

DocuSignService ds = new DocuSignService();

// ── 1. Authenticate ────────────────────────────────────────────────
AuthResponse auth = ds.authenticate(
    tw.integrationKey,          // process variable
    tw.userId,
    tw.privateKeyPem,           // from BAW credential / process variable
    "account-d.docusign.com",   // sandbox; swap for production
    3600L,
    "signature impersonation");

// ── 2. Send envelope ───────────────────────────────────────────────
DocumentInfo doc = new DocumentInfo();
doc.setDocumentName("Contract.pdf");
doc.setDocumentBase64(tw.documentBase64);   // Base64-encoded bytes
doc.setFileExtension("pdf");
doc.setDocumentId("1");

RecipientInfo recip = new RecipientInfo();
recip.setName(tw.signerName);
recip.setEmail(tw.signerEmail);
recip.setRecipientId("1");

SendEnvelopeResponse sent = ds.sendEnvelope(
    auth.getAccessToken(), auth.getAccountId(), auth.getBaseUri(),
    "Please sign the attached contract", "sent",
    Collections.singletonList(doc), Collections.singletonList(recip));

tw.envelopeId = sent.getEnvelopeId();

// ── 3. Check status (polling step / timer event) ───────────────────
EnvelopeStatusResponse status = ds.getEnvelopeStatus(
    auth.getAccessToken(), auth.getAccountId(), auth.getBaseUri(),
    tw.envelopeId);

tw.signatureStatus = status.getStatus();  // "completed", "sent", etc.
```

---

## Key Design Decisions

| Decision                                    | Reason                                                                                                                                                                                                     |
| ------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **No Spring / Jakarta EE**            | BAW toolkit JARs run inside the BAW/WAS classloader — no IoC container. Spring Boot fat-jars conflict with WAS. All instantiation is`new ClassName()`.                                                  |
| **SLF4J API, `scope=provided`**     | Traditional WAS ships its own logging binding; CP4BA Pods use Logback. The JAR declares the API only — the host runtime supplies the implementation at both deployment targets.                           |
| **fat-jar via `maven-shade`**       | Single`.jar` drop-in for the BAW toolkit with all DocuSign SDK + OkHttp deps shaded. Signed-JAR manifests stripped to avoid WAS `SecurityException`. `ServicesResourceTransformer` merges SPI files. |
| **No hardcoded parameters**           | Every credential, URI, scope, and timeout is a method argument. BAW process variables drive all configuration; nothing lives in`application.properties`.                                                 |
| **Both object + flat-arg overloads**  | Flat-argument overloads suit BAW script tasks that bind individual process variables. Object-argument overloads suit coach views that map to a Business Object.                                            |
| **`DocuSignException` (unchecked)** | Wraps all SDK`ApiException`s with an `errorCode` string for easy BAW fault-boundary matching. Carries the HTTP status for diagnostic logging.                                                          |

---

## Sign-Here Tab Placement

The service automatically adds a `SignHere` tab anchored to the text string `/sn1/` on page 1 of the first document. To trigger it, embed the literal text `/sn1/` in your document (e.g. in white text or a comment layer in a PDF).

For precise pixel-coordinate placement or multiple tabs, extend `DocuSignEnvelopeService` or call the `EnvelopesApi` directly after constructing the `ApiClient`.

---

## Traditional vs Container Compatibility

- **SLF4J** declared `scope=provided` — the WAS runtime (traditional) or Logback sidecar (CP4BA) supplies the binding; nothing is double-loaded.
- **No `javax.*` annotations** on model classes — validation is code-level guard clauses inside each service, invisible to any container.
- **`new DocuSignService()`** — zero-argument constructor, no IoC wiring, works equally in a BAW Script task, a Java Integration, or a unit test.

---

## Error Handling

All service methods throw `DocuSignException` (unchecked) on failure.

```java
try {
    AuthResponse auth = ds.authenticate(...);
} catch (com.ibm.baw.docusign.exception.DocuSignException e) {
    // e.getErrorCode()   — machine-readable code, e.g. "AUTH_API_ERROR"
    // e.getHttpStatus()  — HTTP status from DocuSign, or -1 if not applicable
    // e.getMessage()     — human-readable description

    // Optionally build a structured error output for BAW:
    ApiErrorResponse err = ApiErrorResponse.from(e);
}
```

### Error Codes

| Code                   | Thrown by                   | Cause                                       |
| ---------------------- | --------------------------- | ------------------------------------------- |
| `INVALID_REQUEST`    | all                         | `null` request object passed              |
| `INVALID_PARAM`      | all                         | blank or missing required parameter         |
| `AUTH_API_ERROR`     | `DocuSignAuthService`     | DocuSign API rejected the JWT grant         |
| `AUTH_ERROR`         | `DocuSignAuthService`     | Unexpected error during authentication      |
| `NO_ACCOUNT`         | `DocuSignAuthService`     | No DocuSign account found for the user      |
| `ENVELOPE_API_ERROR` | `DocuSignEnvelopeService` | DocuSign API rejected the envelope creation |
| `ENVELOPE_ERROR`     | `DocuSignEnvelopeService` | Unexpected error creating the envelope      |
| `STATUS_API_ERROR`   | `DocuSignStatusService`   | DocuSign API rejected the status request    |
| `STATUS_ERROR`       | `DocuSignStatusService`   | Unexpected error retrieving envelope status |

---

## Running `DocuSignServiceFacadeTester`

`DocuSignServiceFacadeTester` is a standalone command-line end-to-end test for the service. It calls all four facade APIs in sequence — authenticate → send envelope → poll status → download signed document — printing every result so you can verify behaviour before deploying to BAW.

### 1 · Compile and package

```bash
# From the project root (where pom.xml lives)

# Option A — thin JAR (default)
mvn package

# Option B — fat-jar (identical output since there are no runtime deps; kept for script compatibility)
mvn package -P fat-jar
```

The artifact is written to `target/docusign-integration-service-1.0.0.jar`.

Skip tests if you only need the JAR:

```bash
mvn package -DskipTests
```

### 2 · Run

```bash
java -cp target/docusign-integration-service-1.0.0.jar \
     com.ibm.baw.docusign.DocuSignServiceFacadeTester  \
     <integrationKey>    \
     <userId>            \
     <privateKeyPemFile> \
     <oAuthBasePath>     \
     <signerName>        \
     <signerEmail>       \
     <documentFilePath>  \
     <emailSubject>
```

| Position | Argument           | Description                                                                  |
| -------- | ------------------ | ---------------------------------------------------------------------------- |
| 1        | `integrationKey`   | DocuSign Integration Key (OAuth Client ID)                                   |
| 2        | `userId`           | DocuSign user GUID to impersonate                                            |
| 3        | `privateKeyPemFile`| Path to the RSA private key PEM file on disk                                 |
| 4        | `oAuthBasePath`    | `account-d.docusign.com` (sandbox) · `account.docusign.com` (production)    |
| 5        | `signerName`       | Full name of the envelope signer                                             |
| 6        | `signerEmail`      | Email address of the envelope signer                                         |
| 7        | `documentFilePath` | Path to the PDF (or other document) to send for signature                    |
| 8        | `emailSubject`     | Subject line of the DocuSign notification email                              |

### 3 · Example (sandbox)

```bash
java -cp target/docusign-integration-service-1.0.0.jar \
     com.ibm.baw.docusign.DocuSignServiceFacadeTester  \
     "xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx"            \
     "yyyyyyyy-yyyy-yyyy-yyyy-yyyyyyyyyyyy"            \
     "/path/to/private.key"                            \
     "account-d.docusign.com"                          \
     "John Smith"                                      \
     "john.smith@example.com"                          \
     "/path/to/contract.pdf"                           \
     "Please sign the attached contract"
```

### 4 · What the tester does

| Step | Facade call                         | On success                                       | On failure         |
| ---- | ----------------------------------- | ------------------------------------------------ | ------------------ |
| 1    | `DocuSignServiceFacade.authenticate`    | Prints token details (token masked)          | Exits with code 2  |
| 2    | `DocuSignServiceFacade.sendEnvelope`    | Prints `envelopeId` and `status`            | Exits with code 3  |
| 3    | `DocuSignServiceFacade.getEnvelopeStatus` | Polls every 10 s, up to 30 attempts (~5 min) | Logs errors, keeps polling |
| 4    | `DocuSignServiceFacade.getSignedDocument` | Decodes and saves signed PDF next to the source document | Exits with code 4 |

The signed PDF is saved as `signed-<envelopeId>.pdf` in the same directory as `<documentFilePath>`.

### 5 · Consent-required error

If authentication fails with `consent_required`, the tester automatically prints the DocuSign consent URL and attempts to open it in your browser. Open the URL, log in as the DocuSign user configured in `userId`, click **Accept**, then re-run the tester.

```
ACTION: Open the URL below in a browser, log in as your
        DocuSign user, click ACCEPT, then re-run.

  https://account-d.docusign.com/oauth/auth?response_type=code&scope=signature%20impersonation&client_id=<integrationKey>&redirect_uri=https%3A%2F%2Fwww.docusign.com
```
