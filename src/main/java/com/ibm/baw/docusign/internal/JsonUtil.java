package com.ibm.baw.docusign.internal;

/**
 * Minimal JSON parser and builder for DocuSign API responses.
 *
 * <p>Uses only {@code java.lang.String} operations — no Jackson, no Gson.
 * Handles the flat JSON structures returned by the three DocuSign endpoints
 * used by this library. Not a general-purpose parser.
 *
 * <p>Supported operations:
 * <ul>
 *   <li>{@link #getString} — extract a top-level String field</li>
 *   <li>{@link #getLong}   — extract a top-level long field</li>
 *   <li>{@link #getFirstArrayObject} — extract the first object in a JSON array field</li>
 * </ul>
 */
public final class JsonUtil {

    private JsonUtil() {}

    /**
     * Extracts the string value of a top-level JSON field.
     *
     * <p>Example: for {@code {"status":"sent","envelopeId":"abc"}},
     * {@code getString(json, "status")} returns {@code "sent"}.
     *
     * @param json      JSON string.
     * @param fieldName Field name (without quotes).
     * @return Field value, or {@code null} if not found.
     */
    public static String getString(String json, String fieldName) {
        if (json == null) return null;
        // Matches: "fieldName":"value"
        String key = "\"" + fieldName + "\"";
        int keyIdx = json.indexOf(key);
        if (keyIdx < 0) return null;

        int colonIdx = json.indexOf(':', keyIdx + key.length());
        if (colonIdx < 0) return null;

        // Skip whitespace after colon
        int start = colonIdx + 1;
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) start++;

        if (start >= json.length()) return null;

        if (json.charAt(start) == '"') {
            // Quoted string — find closing quote, respecting escaped quotes
            int end = start + 1;
            while (end < json.length()) {
                if (json.charAt(end) == '"' && json.charAt(end - 1) != '\\') break;
                end++;
            }
            return json.substring(start + 1, end);
        } else if (json.charAt(start) == 'n'
                && json.startsWith("null", start)) {
            return null;
        }
        return null;
    }

    /**
     * Extracts the long (numeric) value of a top-level JSON field.
     *
     * @param json      JSON string.
     * @param fieldName Field name.
     * @return Numeric value, or {@code -1} if not found or not numeric.
     */
    public static long getLong(String json, String fieldName) {
        if (json == null) return -1L;
        String key = "\"" + fieldName + "\"";
        int keyIdx = json.indexOf(key);
        if (keyIdx < 0) return -1L;

        int colonIdx = json.indexOf(':', keyIdx + key.length());
        if (colonIdx < 0) return -1L;

        int start = colonIdx + 1;
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) start++;
        if (start >= json.length()) return -1L;

        int end = start;
        while (end < json.length()
                && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '-')) {
            end++;
        }
        try {
            return Long.parseLong(json.substring(start, end));
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    /**
     * Extracts the raw JSON text of the first object inside a named array field.
     *
     * <p>Example: for {@code {"accounts":[{"accountId":"x","baseUri":"y"},...]}},
     * returns {@code {"accountId":"x","baseUri":"y"}}.
     *
     * @param json      JSON string.
     * @param arrayName Array field name.
     * @return Raw JSON of the first array element, or {@code null} if not found.
     */
    public static String getFirstArrayObject(String json, String arrayName) {
        if (json == null) return null;
        String key = "\"" + arrayName + "\"";
        int keyIdx = json.indexOf(key);
        if (keyIdx < 0) return null;

        int arrayStart = json.indexOf('[', keyIdx + key.length());
        if (arrayStart < 0) return null;

        int objStart = json.indexOf('{', arrayStart);
        if (objStart < 0) return null;

        // Walk forward counting braces to find the matching close
        int depth = 0;
        int i = objStart;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) return json.substring(objStart, i + 1);
            }
            i++;
        }
        return null;
    }

    /**
     * Builds a minimal JSON object from an even-length array of key-value pairs.
     * All values are treated as strings (quoted). Pass {@code null} to omit a field.
     *
     * @param keyValues Alternating key, value, key, value… strings.
     * @return JSON object string.
     */
    public static String buildObject(String... keyValues) {
        if (keyValues.length % 2 != 0) {
            throw new IllegalArgumentException("keyValues must have even length");
        }
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (int i = 0; i < keyValues.length; i += 2) {
            String k = keyValues[i];
            String v = keyValues[i + 1];
            if (v == null) continue;
            if (!first) sb.append(',');
            sb.append('"').append(k).append("\":\"").append(escape(v)).append('"');
            first = false;
        }
        return sb.append('}').toString();
    }

    /** Escapes special characters inside a JSON string value. */
    private static String escape(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
