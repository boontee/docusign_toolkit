package com.ibm.baw.docusign.service;

import com.ibm.baw.docusign.exception.DocuSignException;
import com.ibm.baw.docusign.internal.DocuSignHttpClient;
import com.ibm.baw.docusign.internal.JsonUtil;
import com.ibm.baw.docusign.internal.JwtBuilder;
import com.ibm.baw.docusign.model.AuthRequest;
import com.ibm.baw.docusign.model.AuthResponse;

import java.util.logging.Logger;

/**
 * Handles DocuSign JWT (JSON Web Token) Grant authentication.
 *
 * <h3>How JWT Grant works</h3>
 * <ol>
 *   <li>A signed JWT assertion is built from the integration key and RSA private key.</li>
 *   <li>The assertion is POSTed to the DocuSign OAuth token endpoint.</li>
 *   <li>DocuSign returns an access token; a second call resolves the account ID and base URI.</li>
 * </ol>
 *
 * <p>Zero external dependencies — uses only {@code java.security}, {@code java.net},
 * and {@code java.util.logging}.
 */
public class DocuSignAuthService {

    private static final Logger log = Logger.getLogger(DocuSignAuthService.class.getName());

    /** DocuSign OAuth token endpoint path. */
    private static final String TOKEN_PATH = "/oauth/token";

    /** DocuSign user-info endpoint path. */
    private static final String USERINFO_PATH = "/oauth/userinfo";

    /**
     * Authenticates with DocuSign using the JWT User Token Grant flow.
     *
     * @param integrationKey   DocuSign Integration Key (OAuth Client ID).
     * @param userId           DocuSign user GUID to impersonate.
     * @param privateKeyPem    RSA private key in PKCS#8 PEM format.
     * @param oAuthBasePath    OAuth host, e.g. {@code account-d.docusign.com} (sandbox)
     *                         or {@code account.docusign.com} (production).
     * @param expiresInSeconds Token lifetime in seconds (max 3600).
     * @param scopes           Space-separated OAuth scopes,
     *                         e.g. {@code "signature impersonation"}.
     * @return {@link AuthResponse} containing the access token, account ID, and base URI.
     * @throws DocuSignException on any failure.
     */
    public AuthResponse authenticate(
            String integrationKey,
            String userId,
            String privateKeyPem,
            String oAuthBasePath,
            long expiresInSeconds,
            String scopes) {

        validateNotBlank(integrationKey, "integrationKey");
        validateNotBlank(userId,         "userId");
        validateNotBlank(privateKeyPem,  "privateKeyPem");
        validateNotBlank(oAuthBasePath,  "oAuthBasePath");
        validateNotBlank(scopes,         "scopes");

        log.fine("Requesting JWT token for userId=" + userId
                + " on oAuthBasePath=" + oAuthBasePath);

        // ── Step 1: build and sign the JWT assertion ──────────────────────────
        String jwtAssertion = JwtBuilder.build(
                integrationKey, userId, oAuthBasePath,
                scopes, expiresInSeconds, privateKeyPem);

        // ── Step 2: exchange JWT for access token ─────────────────────────────
        // The assertion MUST be URL-encoded — the JWT's Base64url segments can
        // contain '+' (from standard Base64) which would be decoded as a space
        // on the server side, corrupting the signature.
        String tokenUrl  = "https://" + oAuthBasePath + TOKEN_PATH;
        String encodedAssertion;
        try {
            encodedAssertion = java.net.URLEncoder.encode(jwtAssertion, "UTF-8");
        } catch (java.io.UnsupportedEncodingException ex) {
            encodedAssertion = jwtAssertion; // UTF-8 is always supported
        }
        String formBody = "grant_type="
                + "urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Ajwt-bearer"
                + "&assertion=" + encodedAssertion;

        log.info("POSTing JWT grant to: " + tokenUrl);

        String tokenJson = DocuSignHttpClient.postForm(tokenUrl, formBody);

        String accessToken = JsonUtil.getString(tokenJson, "access_token");
        String tokenType   = JsonUtil.getString(tokenJson, "token_type");
        long   expiresIn   = JsonUtil.getLong(tokenJson, "expires_in");

        if (accessToken == null || accessToken.isEmpty()) {
            throw new DocuSignException("AUTH_NO_TOKEN",
                    "DocuSign token response did not contain access_token. Response: " + tokenJson);
        }

        // ── Step 3: resolve account ID and base URI ───────────────────────────
        String userInfoUrl  = "https://" + oAuthBasePath + USERINFO_PATH;
        String userInfoJson = DocuSignHttpClient.get(userInfoUrl, accessToken);

        // Find the default account; fall back to the first account in the array
        String accountId = null;
        String baseUri   = null;

        // The accounts array can have multiple entries; scan for isDefault=true
        String remaining = userInfoJson;
        String firstAccountId  = null;
        String firstBaseUri    = null;

        while (true) {
            String accountsKey = "\"accounts\"";
            int arrIdx = remaining.indexOf(accountsKey);
            if (arrIdx < 0) break;

            String objJson = JsonUtil.getFirstArrayObject(remaining, "accounts");
            if (objJson == null) break;

            String isDefault = JsonUtil.getString(objJson, "is_default");
            String aId       = JsonUtil.getString(objJson, "account_id");
            String aBase     = JsonUtil.getString(objJson, "base_uri");

            if (firstAccountId == null) {
                firstAccountId = aId;
                firstBaseUri   = aBase;
            }
            if ("true".equalsIgnoreCase(isDefault)) {
                accountId = aId;
                baseUri   = aBase;
                break;
            }
            // Advance past this object to check the next element
            int objEnd = remaining.indexOf(objJson) + objJson.length();
            if (objEnd >= remaining.length()) break;
            remaining = remaining.substring(objEnd);
        }

        // Fall back to first account if no default was found
        if (accountId == null) {
            accountId = firstAccountId;
            baseUri   = firstBaseUri;
        }

        if (accountId == null) {
            throw new DocuSignException("NO_ACCOUNT",
                    "No DocuSign account found for userId=" + userId);
        }

        baseUri = baseUri + "/restapi";

        log.info("JWT authentication successful for userId=" + userId
                + ", accountId=" + accountId);

        return new AuthResponse(accessToken, tokenType, expiresIn, accountId, baseUri);
    }

    /**
     * Convenience overload accepting a fully populated {@link AuthRequest} object.
     *
     * @param request populated {@link AuthRequest}; must not be {@code null}.
     * @return {@link AuthResponse}
     * @throws DocuSignException on any failure.
     */
    public AuthResponse authenticate(AuthRequest request) {
        if (request == null) {
            throw new DocuSignException("INVALID_REQUEST", "AuthRequest must not be null");
        }
        return authenticate(
                request.getIntegrationKey(),
                request.getUserId(),
                request.getPrivateKey(),
                request.getOAuthBasePath(),
                request.getExpiresInSeconds(),
                request.getScopes());
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private void validateNotBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new DocuSignException("INVALID_PARAM", fieldName + " must not be blank");
        }
    }
}
