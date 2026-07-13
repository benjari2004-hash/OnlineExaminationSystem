package com.exam.service;

import java.net.ConnectException;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLParameters;

public class OpenAIService implements AIService {

    private static final String SYSTEM_PROMPT =
            "You are a helpful study assistant. "
            + "Help the student understand concepts and clarify terminology. "
            + "Encourage critical thinking rather than giving direct exam answers.";

    private final String              apiKey;
    private final String              model;
    private final String              baseUrl;
    private final Map<String, String> extraHeaders;
    private final HttpClient          client;

    /** Convenience constructor — no extra headers (standard OpenAI). */
    public OpenAIService(String apiKey, String model, String baseUrl) {
        this(apiKey, model, baseUrl, Map.of());
    }

    /** Full constructor — extra headers added to every request (e.g. for OpenRouter). */
    public OpenAIService(String apiKey, String model, String baseUrl,
                         Map<String, String> extraHeaders) {
        this.apiKey       = apiKey;
        this.model        = model;
        this.baseUrl      = baseUrl;
        this.extraHeaders = extraHeaders;

        /*
         * ROOT CAUSE OF "Remote host terminated the handshake":
         *
         * Java's HttpClient defaults to HTTP/2. HTTP/2 over TLS requires ALPN
         * (Application-Layer Protocol Negotiation) — the JVM advertises "h2" in the
         * TLS ClientHello extension. OpenRouter (Cloudflare edge) can close the
         * handshake before completing ALPN negotiation for certain JVM client builds,
         * producing SSLHandshakeException: "Remote host terminated the handshake".
         *
         * FIX: force HTTP/1.1. HTTP/1.1 over TLS does not use ALPN at all.
         * The TLS handshake becomes a plain TLS-only exchange and succeeds.
         *
         * Additional hardening:
         *  - SSLParameters restricts to TLS 1.2 / 1.3 (drops legacy TLS 1.0/1.1)
         *  - followRedirects handles any Cloudflare 301/302 redirects
         *  - connectTimeout raised to 20 s for slower networks
         */
        SSLParameters sslParams = new SSLParameters();
        sslParams.setProtocols(new String[]{"TLSv1.3", "TLSv1.2"});

        this.client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)   // ← the actual fix
                .sslParameters(sslParams)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(20))
                .build();
    }

    @Override
    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    @Override
    public String chat(String userMessage, List<ChatMessage> history) throws Exception {
        if (!isConfigured()) {
            throw new IllegalStateException("API key not configured.");
        }

        // ── Diagnostics ─────────────────────────────────────────────────────────
        System.out.println("[AI] ── Request Diagnostics ─────────────────────────────");
        System.out.println("[AI] Java version  : " + System.getProperty("java.version"));
        System.out.println("[AI] Provider URL  : " + baseUrl + "/chat/completions");
        System.out.println("[AI] Model         : " + model);
        System.out.println("[AI] HTTP version  : HTTP/1.1 (forced — prevents ALPN handshake failure)");
        System.out.println("[AI] TLS protocols : TLSv1.3, TLSv1.2");
        System.out.println("[AI] Extra headers : " + extraHeaders.keySet());
        System.out.println("[AI] ────────────────────────────────────────────────────");

        // Keep last 10 history entries to avoid token overflow.
        List<ChatMessage> trimmed = history.size() > 10
                ? history.subList(history.size() - 10, history.size())
                : history;

        String body = buildRequestBody(userMessage, trimmed);

        HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/chat/completions"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                // User-Agent prevents CDN/WAF rejection of anonymous Java requests
                .header("User-Agent",
                        "OnlineExaminationSystem/1.0 Java/"
                        + System.getProperty("java.version"))
                .timeout(Duration.ofSeconds(60))
                .POST(HttpRequest.BodyPublishers.ofString(body));
        extraHeaders.forEach(reqBuilder::header);
        HttpRequest request = reqBuilder.build();

        long t0 = System.currentTimeMillis();
        HttpResponse<String> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());

        } catch (SSLHandshakeException e) {
            // Print the full chain so we can see the exact TLS failure reason.
            System.err.println("[AI] !! SSL HANDSHAKE FAILED !!");
            System.err.println("[AI] Root cause: " + rootCause(e).getMessage());
            e.printStackTrace();
            throw new Exception(
                "TLS handshake failed — cannot connect to " + baseUrl + ".\n\n"
                + "Root cause: " + rootCause(e).getMessage() + "\n\n"
                + "The HTTP/1.1 fix should have resolved this. If it persists:\n"
                + "  • Check your firewall / corporate proxy settings\n"
                + "  • Ensure the host is reachable from this network\n"
                + "  • Try provider=ollama (local, no TLS required)");

        } catch (UnknownHostException e) {
            System.err.println("[AI] Unknown host: " + e.getMessage());
            throw new Exception(
                "Cannot resolve host — no internet connection?\n"
                + "Host: " + e.getMessage());

        } catch (ConnectException e) {
            System.err.println("[AI] ConnectException:");
            e.printStackTrace();
            throw new Exception(
                "Cannot connect to " + baseUrl + ".\n"
                + "Check your internet connection.");

        } catch (HttpTimeoutException e) {
            throw new Exception(
                "Request timed out (60 s). The server may be slow or unreachable.");

        } catch (Exception e) {
            // Catch-all: print full stack trace so the root cause is never swallowed.
            System.err.println("[AI] Unexpected send() exception: " + e.getClass().getName()
                    + " — " + e.getMessage());
            e.printStackTrace();
            throw new Exception(
                "Connection error: " + rootCause(e).getMessage()
                + "\n(see console for full stack trace)");
        }

        long ms = System.currentTimeMillis() - t0;
        int    status       = response.statusCode();
        String responseBody = response.body();

        System.out.println("[AI] HTTP " + status + "  (" + ms + " ms)");
        System.out.println("[AI] Response (first 300 chars): "
                + (responseBody.length() > 300
                        ? responseBody.substring(0, 300) + "…"
                        : responseBody));

        // ── HTTP error handling ──────────────────────────────────────────────────
        if (status == 401) {
            throw new Exception(
                "Authentication failed (401) — your API key is invalid or expired.\n"
                + "Update api.key in ai.properties.");
        }
        if (status == 403) {
            throw new Exception(
                "Access denied (403) — your API key does not have permission for this model.");
        }
        if (status == 404) {
            throw new Exception(
                "Endpoint not found (404) — wrong base URL?\n"
                + "Used: " + baseUrl + "/chat/completions");
        }
        if (status == 429) {
            throw new Exception(
                "Rate limit exceeded (429) — please wait a moment and try again.");
        }
        if (status == 500 || status == 503) {
            throw new Exception(
                "Server error (" + status + ") — the AI service is temporarily unavailable.");
        }
        if (status != 200) {
            String errorMsg = extractJsonString(responseBody, "message");
            throw new Exception(errorMsg != null
                    ? "API error: " + errorMsg
                    : "Unexpected HTTP " + status + " from " + baseUrl + "\n"
                    + "Body: " + responseBody.substring(0, Math.min(300, responseBody.length())));
        }

        String content = extractContent(responseBody);
        if (content == null) {
            System.err.println("[AI] Could not parse response body: " + responseBody);
            throw new Exception("Invalid response — could not extract the assistant reply.");
        }
        return content;
    }

    // ── Request building ──────────────────────────────────────────────────────

    private String buildRequestBody(String userMessage, List<ChatMessage> history) {
        StringBuilder msgs = new StringBuilder("[");
        appendJsonMessage(msgs, "system", SYSTEM_PROMPT);
        for (ChatMessage m : history) {
            msgs.append(",");
            appendJsonMessage(msgs, m.role(), m.content());
        }
        msgs.append(",");
        appendJsonMessage(msgs, "user", userMessage);
        msgs.append("]");

        return "{\"model\":\"" + escape(model) + "\","
             + "\"messages\":" + msgs + ","
             + "\"max_tokens\":1024}";
    }

    private void appendJsonMessage(StringBuilder sb, String role, String content) {
        sb.append("{\"role\":\"").append(escape(role))
          .append("\",\"content\":\"").append(escape(content))
          .append("\"}");
    }

    // ── Response parsing ──────────────────────────────────────────────────────

    /** Finds "choices" then extracts the first message content value. */
    private String extractContent(String json) {
        int choicesIdx = json.indexOf("\"choices\"");
        if (choicesIdx == -1) return null;
        int contentIdx = json.indexOf("\"content\":", choicesIdx);
        if (contentIdx == -1) return null;
        contentIdx += 10;
        while (contentIdx < json.length() && json.charAt(contentIdx) == ' ') contentIdx++;
        if (contentIdx >= json.length()) return null;
        if (json.startsWith("null", contentIdx)) return null;
        if (json.charAt(contentIdx) != '"') return null;
        return parseJsonString(json, contentIdx + 1);
    }

    /** Extracts the value of the first occurrence of "key":"..." in json. */
    private String extractJsonString(String json, String key) {
        int idx = json.indexOf("\"" + key + "\":");
        if (idx == -1) return null;
        idx += key.length() + 3;
        while (idx < json.length() && json.charAt(idx) == ' ') idx++;
        if (idx >= json.length() || json.charAt(idx) != '"') return null;
        return parseJsonString(json, idx + 1);
    }

    /** Parses a JSON string starting right after the opening quote. */
    private String parseJsonString(String json, int start) {
        StringBuilder sb = new StringBuilder();
        int i = start;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '"') break;
            if (c == '\\' && i + 1 < json.length()) {
                i++;
                char esc = json.charAt(i);
                switch (esc) {
                    case 'n'  -> sb.append('\n');
                    case 't'  -> sb.append('\t');
                    case 'r'  -> sb.append('\r');
                    case '"'  -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/'  -> sb.append('/');
                    case 'u'  -> {
                        if (i + 4 < json.length()) {
                            try {
                                int codePoint = Integer.parseInt(
                                        json.substring(i + 1, i + 5), 16);
                                sb.appendCodePoint(codePoint);
                                i += 4;
                            } catch (NumberFormatException ignored) { sb.append("\\u"); }
                        }
                    }
                    default -> { sb.append('\\'); sb.append(esc); }
                }
            } else {
                sb.append(c);
            }
            i++;
        }
        return sb.toString();
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    /** Walks the exception cause chain to find the deepest root cause. */
    private static Throwable rootCause(Throwable t) {
        Throwable cause = t;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause;
    }
}
