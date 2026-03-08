package pro.kaleert.stt;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CloudflareWorkersAiClient {
    private static final Pattern TEXT_PATTERN = Pattern.compile("\"text\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
    private static final Pattern TRANSCRIPT_PATTERN = Pattern.compile("\"transcript\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
    private static final Pattern MESSAGE_PATTERN = Pattern.compile("\"message\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .build();

    public String transcribe(AppConfig config, byte[] wavBytes) throws IOException, InterruptedException {
        return transcribe(config, wavBytes, config.language());
    }

    public String transcribe(AppConfig config, byte[] wavBytes, String language) throws IOException, InterruptedException {
        config.validateForTranscription();

        String requestBody = buildRequestBody(config, wavBytes, language);

        URI uri = URI.create("https://api.cloudflare.com/client/v4/accounts/"
                + config.accountId()
                + "/ai/run/"
                + config.model());

        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofMinutes(2))
                .header("Authorization", "Bearer " + config.apiToken())
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        String responseBody = response.body();
        if (response.statusCode() / 100 != 2) {
            throw new IOException("Workers AI request failed: HTTP "
                    + response.statusCode()
                    + " - "
                    + extractFirst(MESSAGE_PATTERN, responseBody, responseBody));
        }

        String text = extractFirst(TEXT_PATTERN, responseBody, null);
        if (text == null) {
            text = extractFirst(TRANSCRIPT_PATTERN, responseBody, null);
        }
        if (text == null) {
            // retry once — sometimes Workers may return an empty body transiently
            HttpResponse<String> retryResponse = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String retryBody = retryResponse.body();
            String retryText = extractFirst(TEXT_PATTERN, retryBody, null);
            if (retryText == null) {
                retryText = extractFirst(TRANSCRIPT_PATTERN, retryBody, null);
            }
            if (retryText == null) {
                String snippet = responseBody == null ? "" : (responseBody.length() > 1000 ? responseBody.substring(0, 1000) + "..." : responseBody);
                throw new IOException("Workers AI response does not contain recognized text. Response snippet: " + snippet);
            }
            return unescapeJson(retryText).trim();
        }
        return unescapeJson(text).trim();
    }

    private static String buildRequestBody(AppConfig config, byte[] wavBytes, String language) {
        StringBuilder builder = new StringBuilder();
        builder.append('{');
        builder.append("\"audio\":\"")
                .append(Base64.getEncoder().encodeToString(wavBytes))
                .append('"');
        builder.append(",\"task\":\"transcribe\"");
        builder.append(",\"vad_filter\":true");
        appendJsonString(builder, "language", language);
        appendJsonString(builder, "initial_prompt", config.prompt());
        builder.append('}');
        return builder.toString();
    }

    private static void appendJsonString(StringBuilder builder, String key, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        builder.append(",\"")
                .append(key)
                .append("\":\"")
                .append(escapeJson(value))
                .append('"');
    }

    private static String escapeJson(String value) {
        StringBuilder builder = new StringBuilder(value.length() + 8);
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            switch (current) {
                case '"' -> builder.append("\\\"");
                case '\\' -> builder.append("\\\\");
                case '\b' -> builder.append("\\b");
                case '\f' -> builder.append("\\f");
                case '\n' -> builder.append("\\n");
                case '\r' -> builder.append("\\r");
                case '\t' -> builder.append("\\t");
                default -> {
                    if (current < 0x20) {
                        builder.append(String.format("\\u%04x", (int) current));
                    } else {
                        builder.append(current);
                    }
                }
            }
        }
        return builder.toString();
    }

    private static String extractFirst(Pattern pattern, String body, String fallback) {
        Matcher matcher = pattern.matcher(body);
        if (!matcher.find()) {
            return fallback;
        }
        return matcher.group(1);
    }

    private static String unescapeJson(String value) {
        StringBuilder builder = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);
            if (current != '\\' || i + 1 >= value.length()) {
                builder.append(current);
                continue;
            }

            char next = value.charAt(++i);
            switch (next) {
                case '"', '\\', '/' -> builder.append(next);
                case 'b' -> builder.append('\b');
                case 'f' -> builder.append('\f');
                case 'n' -> builder.append('\n');
                case 'r' -> builder.append('\r');
                case 't' -> builder.append('\t');
                case 'u' -> {
                    if (i + 4 >= value.length()) {
                        builder.append("\\u");
                        break;
                    }
                    String hex = value.substring(i + 1, i + 5);
                    builder.append((char) Integer.parseInt(hex, 16));
                    i += 4;
                }
                default -> builder.append(next);
            }
        }
        return builder.toString();
    }
}
