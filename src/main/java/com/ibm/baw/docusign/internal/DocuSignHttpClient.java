package com.ibm.baw.docusign.internal;

import com.ibm.baw.docusign.exception.DocuSignException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

/**
 * Minimal HTTP client for DocuSign REST API calls.
 *
 * <p>Uses only {@code java.net.HttpURLConnection} — no OkHttp, no Apache HttpClient.
 * Compatible with every JVM that ships with Java 11, including IBM J9 on traditional WAS
 * and OpenJ9/HotSpot on CP4BA containers.
 */
public final class DocuSignHttpClient {

    /** Default connect + read timeout in milliseconds. */
    private static final int TIMEOUT_MS = 30_000;

    private DocuSignHttpClient() {}

    /**
     * Sends a POST request with {@code application/x-www-form-urlencoded} body.
     * Used for the OAuth token endpoint.
     *
     * @param urlString Full URL.
     * @param formBody  URL-encoded body, e.g. {@code "grant_type=urn:...&assertion=..."}.
     * @return Response body as a String.
     * @throws DocuSignException on HTTP error or I/O failure.
     */
    public static String postForm(String urlString, String formBody) {
        return post(urlString, "application/x-www-form-urlencoded", formBody, null);
    }

    /**
     * Sends a POST request with {@code application/json} body and a Bearer token.
     *
     * @param urlString   Full URL.
     * @param jsonBody    JSON body string.
     * @param accessToken Bearer token (added as {@code Authorization: Bearer …}).
     * @return Response body as a String.
     * @throws DocuSignException on HTTP error or I/O failure.
     */
    public static String postJson(String urlString, String jsonBody, String accessToken) {
        return post(urlString, "application/json", jsonBody, accessToken);
    }

    /**
     * Sends a GET request with a Bearer token.
     *
     * @param urlString   Full URL.
     * @param accessToken Bearer token.
     * @return Response body as a String.
     * @throws DocuSignException on HTTP error or I/O failure.
     */
    public static String get(String urlString, String accessToken) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlString);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/json");
            if (accessToken != null && !accessToken.isEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer " + accessToken);
            }
            return readResponse(conn, urlString);
        } catch (DocuSignException e) {
            throw e;
        } catch (IOException e) {
            throw new DocuSignException("HTTP_IO_ERROR",
                    "GET " + urlString + " failed: " + e.getMessage(), e);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    // ── Private ───────────────────────────────────────────────────────────────

    private static String post(
            String urlString, String contentType, String body, String accessToken) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlString);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", contentType);
            conn.setRequestProperty("Accept", "application/json");
            if (accessToken != null && !accessToken.isEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer " + accessToken);
            }

            byte[] bodyBytes = body.getBytes(StandardCharsets.UTF_8);
            conn.setRequestProperty("Content-Length", String.valueOf(bodyBytes.length));

            try (OutputStream os = conn.getOutputStream()) {
                os.write(bodyBytes);
            }

            return readResponse(conn, urlString);
        } catch (DocuSignException e) {
            throw e;
        } catch (IOException e) {
            throw new DocuSignException("HTTP_IO_ERROR",
                    "POST " + urlString + " failed: " + e.getMessage(), e);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /**
     * Reads the response body; throws {@link DocuSignException} for non-2xx status codes.
     */
    private static String readResponse(HttpURLConnection conn, String url) throws IOException {
        int status = conn.getResponseCode();
        boolean success = status >= 200 && status < 300;

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                success ? conn.getInputStream() : conn.getErrorStream(),
                StandardCharsets.UTF_8))) {
            String body = reader.lines().collect(Collectors.joining("\n"));
            if (!success) {
                throw new DocuSignException("HTTP_ERROR_" + status, status,
                        "DocuSign API returned HTTP " + status + " for " + url
                                + ". Body: " + body, null);
            }
            return body;
        }
    }
}
