package com.ibm.baw.docusign.service;

import com.ibm.baw.docusign.exception.DocuSignException;
import com.ibm.baw.docusign.internal.DocuSignHttpClient;
import com.ibm.baw.docusign.internal.JsonUtil;
import com.ibm.baw.docusign.model.EnvelopeStatusRequest;
import com.ibm.baw.docusign.model.EnvelopeStatusResponse;

import java.util.logging.Logger;

/**
 * Retrieves the current status of a DocuSign envelope via the eSign REST API v2.1.
 *
 * <p>Possible DocuSign envelope statuses:
 * <ul>
 *   <li>{@code created}   — envelope created but not yet sent</li>
 *   <li>{@code sent}      — sent to recipients; awaiting signature</li>
 *   <li>{@code delivered} — viewed by at least one recipient</li>
 *   <li>{@code signed}    — signed by at least one recipient</li>
 *   <li>{@code completed} — all required recipients have signed</li>
 *   <li>{@code declined}  — at least one recipient declined</li>
 *   <li>{@code voided}    — cancelled by the sender</li>
 * </ul>
 *
 * <p>Zero external dependencies — uses only {@code java.net.HttpURLConnection}.
 */
public class DocuSignStatusService {

    private static final Logger log = Logger.getLogger(DocuSignStatusService.class.getName());

    /**
     * Returns the current state of a DocuSign envelope.
     *
     * @param accessToken Bearer token from {@link DocuSignAuthService#authenticate}.
     * @param accountId   DocuSign account ID from the auth response.
     * @param baseUri     DocuSign REST API base URI from the auth response
     *                    (e.g. {@code https://na4.docusign.net/restapi}).
     * @param envelopeId  Unique envelope identifier returned when the envelope was created.
     * @return {@link EnvelopeStatusResponse} with current status and key timestamps.
     * @throws DocuSignException on any API or validation failure.
     */
    public EnvelopeStatusResponse getEnvelopeStatus(
            String accessToken,
            String accountId,
            String baseUri,
            String envelopeId) {

        validateNotBlank(accessToken, "accessToken");
        validateNotBlank(accountId,   "accountId");
        validateNotBlank(baseUri,     "baseUri");
        validateNotBlank(envelopeId,  "envelopeId");

        log.fine("Fetching envelope status: envelopeId=" + envelopeId
                + ", accountId=" + accountId);

        String url = baseUri + "/v2.1/accounts/" + accountId
                + "/envelopes/" + envelopeId;

        String responseJson = DocuSignHttpClient.get(url, accessToken);

        EnvelopeStatusResponse resp = new EnvelopeStatusResponse();
        resp.setEnvelopeId(          JsonUtil.getString(responseJson, "envelopeId"));
        resp.setStatus(              JsonUtil.getString(responseJson, "status"));
        resp.setStatusChangedDateTime(JsonUtil.getString(responseJson, "statusChangedDateTime"));
        resp.setEmailSubject(        JsonUtil.getString(responseJson, "emailSubject"));
        resp.setSentDateTime(        JsonUtil.getString(responseJson, "sentDateTime"));
        resp.setCompletedDateTime(   JsonUtil.getString(responseJson, "completedDateTime"));
        resp.setExpirationDateTime(  JsonUtil.getString(responseJson, "expireDateTime"));

        // Sender block: {"sender":{"userName":"...","email":"..."}}
        String senderJson = JsonUtil.getFirstArrayObject(responseJson + "}", "sender");
        if (senderJson == null) {
            // sender is an object, not an array — extract inline
            int senderIdx = responseJson.indexOf("\"sender\"");
            if (senderIdx >= 0) {
                int objStart = responseJson.indexOf('{', senderIdx + 8);
                if (objStart >= 0) {
                    int depth = 0, i = objStart;
                    while (i < responseJson.length()) {
                        char c = responseJson.charAt(i);
                        if (c == '{') depth++;
                        else if (c == '}' && --depth == 0) {
                            senderJson = responseJson.substring(objStart, i + 1);
                            break;
                        }
                        i++;
                    }
                }
            }
        }
        if (senderJson != null) {
            resp.setSenderName(  JsonUtil.getString(senderJson, "userName"));
            resp.setSenderEmail( JsonUtil.getString(senderJson, "email"));
        }

        log.info("Envelope status retrieved: envelopeId=" + resp.getEnvelopeId()
                + ", status=" + resp.getStatus());

        return resp;
    }

    /**
     * Convenience overload accepting a fully populated {@link EnvelopeStatusRequest}.
     *
     * @param request populated request object; must not be {@code null}.
     * @return {@link EnvelopeStatusResponse}
     * @throws DocuSignException on any failure.
     */
    public EnvelopeStatusResponse getEnvelopeStatus(EnvelopeStatusRequest request) {
        if (request == null) {
            throw new DocuSignException("INVALID_REQUEST",
                    "EnvelopeStatusRequest must not be null");
        }
        return getEnvelopeStatus(
                request.getAccessToken(),
                request.getAccountId(),
                request.getBaseUri(),
                request.getEnvelopeId());
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private void validateNotBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new DocuSignException("INVALID_PARAM", fieldName + " must not be blank");
        }
    }
}
