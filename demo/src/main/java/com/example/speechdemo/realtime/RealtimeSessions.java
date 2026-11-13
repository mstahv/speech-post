package com.example.speechdemo.realtime;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vaadin.draiv.ai.presenter.PresenterToolCatalog;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * Mints short-lived OpenAI Realtime sessions for the browser and runs the tools the voice model
 * calls. The API key never leaves the server; the browser only gets an ephemeral client secret and
 * talks to OpenAI directly over WebRTC.
 *
 * <p>The tools are draiv's capability tools ({@code inspect}, {@code apply}, {@code navigate}, …),
 * the same catalogue the text agent uses, so a spoken request reaches the UI the same way a typed
 * one does.
 */
@Service
public class RealtimeSessions {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String SESSION_URL = "https://api.openai.com/v1/realtime/client_secrets";
    private static final String CALLS_URL = "https://api.openai.com/v1/realtime/calls";

    private final String apiKey;
    private final String model;
    private final String voice;
    private final PresenterToolCatalog tools;
    private final RestClient http = RestClient.create();

    public RealtimeSessions(@Value("${spring.ai.openai.api-key:}") String apiKey,
            @Value("${openai.realtime.model:gpt-realtime}") String model,
            @Value("${openai.realtime.voice:marin}") String voice,
            @Qualifier("chatToolCatalog") ObjectProvider<PresenterToolCatalog> tools) {
        this.apiKey = apiKey;
        this.model = model;
        this.voice = voice;
        this.tools = tools.getIfAvailable();
    }

    public boolean isEnabled() {
        return apiKey != null && !apiKey.isBlank() && tools != null;
    }

    /** A session for the browser as JSON: {@code client_secret}, {@code model}, {@code calls_url}. */
    public String mint(String instructions) {
        if (!isEnabled()) {
            return error("Voice is not configured (OPENAI_API_KEY).");
        }
        try {
            String response = http.post().uri(SESSION_URL)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(sessionRequest(instructions).toString())
                    .retrieve().body(String.class);
            JsonNode raw = MAPPER.readTree(response);
            String secret = raw.path("value").asText(raw.path("client_secret").path("value").asText(null));
            if (secret == null) {
                return error("OpenAI returned no client secret.");
            }
            ObjectNode forBrowser = MAPPER.createObjectNode();
            forBrowser.put("client_secret", secret);
            forBrowser.put("model", raw.path("session").path("model").asText(model));
            forBrowser.put("calls_url", CALLS_URL);
            return forBrowser.toString();
        } catch (Exception e) {
            return error("Could not open a voice session: " + e.getMessage());
        }
    }

    /** One tool call, as JSON for the model. Bind the UI first ({@code AssistedUi.callWith}). */
    public String invoke(String name, String argsJson) {
        try {
            if (!tools.knows(name)) {
                return error("Unknown tool: " + name);
            }
            JsonNode args = argsJson == null || argsJson.isBlank()
                    ? MAPPER.createObjectNode() : MAPPER.readTree(argsJson);
            JsonNode result = tools.invoke(name, args);
            return result == null ? "null" : result.toString();
        } catch (Exception e) {
            return error(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
    }

    /**
     * {@code POST /v1/realtime/client_secrets}: a speech-to-speech session with server-side voice
     * activity detection, so the model answers when the user stops talking and can be interrupted,
     * a transcription of what the user said (shown on screen), and the draiv tools as functions.
     */
    private ObjectNode sessionRequest(String instructions) {
        ObjectNode body = MAPPER.createObjectNode();
        ObjectNode session = body.putObject("session");
        session.put("type", "realtime");
        session.put("model", model);
        session.put("instructions", instructions);
        session.putArray("output_modalities").add("audio");

        ObjectNode audio = session.putObject("audio");
        ObjectNode input = audio.putObject("input");
        ObjectNode vad = input.putObject("turn_detection");
        vad.put("type", "server_vad");
        vad.put("create_response", true);
        vad.put("interrupt_response", true);
        vad.put("silence_duration_ms", 700);
        ObjectNode transcription = input.putObject("transcription");
        transcription.put("model", "gpt-4o-mini-transcribe");
        transcription.put("language", "fi");   // TEMPORARY: trying Finnish; the demo is in English
        audio.putObject("output").put("voice", voice);

        ArrayNode functions = session.putArray("tools");
        for (PresenterToolCatalog.ToolSpec spec : tools.catalog()) {
            ObjectNode tool = functions.addObject();
            tool.put("type", "function");
            tool.put("name", spec.name());
            tool.put("description", spec.description());
            tool.set("parameters", spec.parameters());
        }
        return body;
    }

    private static String error(String message) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("error", message);
        return node.toString();
    }
}
