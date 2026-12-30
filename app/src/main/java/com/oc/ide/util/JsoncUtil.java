package com.oc.ide.util;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Minimal JSONC (JSON with Comments & trailing commas) helper for reading
 * user-edited {@code opencode.json} files without external dependencies.
 */
public final class JsoncUtil {

    private JsoncUtil() {
    }

    /**
     * Parses a JSON or JSONC object string into a {@link JSONObject}.
     * Supports {@code // line} comments, {@code /* block *\/} comments,
     * and trailing commas before {@code }} or {@code ]}, while preserving
     * string contents (including URLs like {@code https://...}).
     */
    public static JSONObject parseObject(String raw) throws JSONException {
        if (raw == null) {
            throw new JSONException("Input is null");
        }
        String cleaned = stripCommentsAndTrailingCommas(raw).trim();
        if (cleaned.isEmpty()) {
            return new JSONObject();
        }
        return new JSONObject(cleaned);
    }

    /**
     * Strips {@code //} and {@code /* *\/} comments outside double-quoted strings,
     * then removes trailing commas immediately preceding {@code }} or {@code ]}.
     */
    public static String stripCommentsAndTrailingCommas(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        int len = raw.length();
        // Strip leading UTF-8 BOM if present.
        int start = raw.charAt(0) == '\uFEFF' ? 1 : 0;

        StringBuilder noComments = new StringBuilder(len - start);
        boolean inString = false;
        boolean escaped = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;

        for (int i = start; i < len; i++) {
            char c = raw.charAt(i);
            char next = (i + 1 < len) ? raw.charAt(i + 1) : '\0';

            if (inLineComment) {
                if (c == '\n' || c == '\r') {
                    inLineComment = false;
                    noComments.append(c);
                }
                continue;
            }

            if (inBlockComment) {
                if (c == '*' && next == '/') {
                    inBlockComment = false;
                    i++;
                } else if (c == '\n' || c == '\r') {
                    noComments.append(c);
                }
                continue;
            }

            if (inString) {
                noComments.append(c);
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }

            if (c == '"') {
                inString = true;
                noComments.append(c);
                continue;
            }

            if (c == '/' && next == '/') {
                inLineComment = true;
                i++;
                continue;
            }

            if (c == '/' && next == '*') {
                inBlockComment = true;
                i++;
                continue;
            }

            noComments.append(c);
        }

        // Remove trailing commas before '}' or ']' outside strings.
        String src = noComments.toString();
        int slen = src.length();
        StringBuilder out = new StringBuilder(slen);
        inString = false;
        escaped = false;

        for (int i = 0; i < slen; i++) {
            char c = src.charAt(i);

            if (inString) {
                out.append(c);
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }

            if (c == '"') {
                inString = true;
                out.append(c);
                continue;
            }

            if (c == ',') {
                int j = i + 1;
                while (j < slen && Character.isWhitespace(src.charAt(j))) {
                    j++;
                }
                if (j < slen && (src.charAt(j) == '}' || src.charAt(j) == ']')) {
                    // Skip trailing comma.
                    continue;
                }
            }

            out.append(c);
        }

        return out.toString();
    }
}
