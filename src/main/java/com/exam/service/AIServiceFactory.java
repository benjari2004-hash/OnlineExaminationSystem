package com.exam.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Properties;

public final class AIServiceFactory {

    private static volatile AIService instance;

    private AIServiceFactory() {}

    public static AIService getInstance() {
        if (instance == null) {
            synchronized (AIServiceFactory.class) {
                if (instance == null) {
                    instance = create();
                }
            }
        }
        return instance;
    }

    // ── Factory ───────────────────────────────────────────────────────────────

    private static AIService create() {
        Properties props = loadProperties();
        String provider = props.getProperty("provider", "openai").trim().toLowerCase();
        System.out.println("[AI] provider = " + provider);

        AIService svc = switch (provider) {
            case "ollama"     -> buildOllama(props);
            case "openrouter" -> buildOpenRouter(props);
            default           -> buildOpenAI(props);
        };

        System.out.println("[AI] isConfigured = " + svc.isConfigured());
        return svc;
    }

    private static AIService buildOpenAI(Properties props) {
        String apiKey  = props.getProperty("api.key", "").trim();
        String model   = props.getProperty("model",   "gpt-4o-mini").trim();
        String baseUrl = props.getProperty("base.url", "https://api.openai.com/v1").trim();
        System.out.println("[AI] OpenAI model = " + model
                + "  |  api.key set = " + !apiKey.isBlank()
                + (apiKey.isBlank() ? "" : " (" + apiKey.length() + " chars)"));
        return new OpenAIService(apiKey, model, baseUrl);
    }

    private static AIService buildOpenRouter(Properties props) {
        String apiKey  = props.getProperty("api.key", "").trim();
        String model   = props.getProperty("model", "openai/gpt-4.1-mini").trim();
        String baseUrl = props.getProperty("base.url", "").trim();
        if (baseUrl.isEmpty() || baseUrl.equals("https://api.openai.com/v1")) {
            baseUrl = "https://openrouter.ai/api/v1";
        }
        System.out.println("[AI] OpenRouter baseUrl = " + baseUrl
                + "  |  model = " + model
                + "  |  api.key set = " + !apiKey.isBlank());
        Map<String, String> hdrs = Map.of(
            "HTTP-Referer", "http://localhost",
            "X-Title",      "Online Examination System"
        );
        return new OpenAIService(apiKey, model, baseUrl, hdrs);
    }

    private static AIService buildOllama(Properties props) {
        String url   = props.getProperty("ollama.url",   "http://localhost:11434").trim();
        String model = props.getProperty("ollama.model",
                           props.getProperty("model", "llama3")).trim();
        System.out.println("[AI] Ollama url = " + url + "  |  model = " + model);
        return new OllamaService(model, url);
    }

    // ── Properties loading ────────────────────────────────────────────────────

    private static Properties loadProperties() {
        Properties props = new Properties();
        InputStream in   = findPropertiesStream();

        if (in == null) {
            System.err.println("[AI] ai.properties not found on classpath or filesystem.");
            System.err.println("[AI] Create src/main/resources/ai.properties and rebuild, or");
            System.err.println("[AI] place ai.properties in the project root directory.");
            return props;
        }

        try (in) {
            props.load(in);
            System.out.println("[AI] ai.properties loaded. Keys: " + props.keySet());
        } catch (IOException e) {
            System.err.println("[AI] Error parsing ai.properties: " + e.getMessage());
        }
        return props;
    }

    public static String diagnose() {
        InputStream stream = findPropertiesStream();
        if (stream == null) {
            return "ai.properties: NOT FOUND\n\n"
                 + "Create the file at:\n"
                 + "  src/main/resources/ai.properties\n"
                 + "then rebuild with: mvn compile\n\n"
                 + "Or place ai.properties in the project root directory.";
        }

        Properties props = new Properties();
        try (stream) {
            props.load(stream);
        } catch (IOException e) {
            return "ai.properties: found but unreadable — " + e.getMessage();
        }

        StringBuilder sb = new StringBuilder("ai.properties: loaded\n");
        String provider = props.getProperty("provider", "").trim().toLowerCase();
        sb.append("provider: ")
          .append(provider.isEmpty() ? "(not set — defaulting to openai)" : provider)
          .append("\n");

        if ("ollama".equals(provider)) {
            String url   = props.getProperty("ollama.url",   "http://localhost:11434").trim();
            String model = props.getProperty("ollama.model",
                               props.getProperty("model", "llama3")).trim();
            sb.append("ollama.url: ").append(url).append("\n");
            sb.append("model: ").append(model).append("\n");
            sb.append("\n-> No API key required for Ollama.\n");
            sb.append("  Make sure Ollama is running: ollama serve");
        } else if ("openrouter".equals(provider)) {
            String apiKey = props.getProperty("api.key", "").trim();
            sb.append("api.key: ");
            if (apiKey.isBlank()) {
                sb.append("EMPTY\n\nSet api.key=sk-or-v1-... in ai.properties.");
            } else {
                sb.append("set (").append(apiKey.length()).append(" chars)\n");
            }
            sb.append("\nmodel: ").append(props.getProperty("model", "openai/gpt-4.1-mini")).append("\n");
            sb.append("base.url: https://openrouter.ai/api/v1 (automatic)\n");
            sb.append("extra headers: HTTP-Referer, X-Title (automatic)");
        } else {
            String apiKey = props.getProperty("api.key", "").trim();
            sb.append("api.key: ");
            if (apiKey.isBlank()) {
                sb.append("EMPTY\n\n");
                sb.append("Set api.key=sk-... in ai.properties.\n");
                sb.append("No rebuild needed if you place ai.properties\n");
                sb.append("in the project root directory.");
            } else {
                sb.append("set (").append(apiKey.length()).append(" chars)\n");
            }
            sb.append("\nmodel: ").append(props.getProperty("model", "gpt-4o-mini")).append("\n");
            sb.append("base.url: ").append(props.getProperty("base.url", "https://api.openai.com/v1"));
        }
        return sb.toString();
    }

    private static InputStream findPropertiesStream() {
        InputStream in = AIServiceFactory.class.getResourceAsStream("/ai.properties");
        if (in != null) { System.out.println("[AI] ai.properties source: classpath (/)"); return in; }

        in = AIServiceFactory.class.getClassLoader().getResourceAsStream("ai.properties");
        if (in != null) { System.out.println("[AI] ai.properties source: classloader"); return in; }

        File cwd = new File("ai.properties");
        if (cwd.exists()) {
            try {
                System.out.println("[AI] ai.properties source: " + cwd.getAbsolutePath());
                return new FileInputStream(cwd);
            } catch (IOException ignored) {}
        }

        File src = new File("src/main/resources/ai.properties");
        if (src.exists()) {
            try {
                System.out.println("[AI] ai.properties source: " + src.getAbsolutePath());
                return new FileInputStream(src);
            } catch (IOException ignored) {}
        }

        return null;
    }
}