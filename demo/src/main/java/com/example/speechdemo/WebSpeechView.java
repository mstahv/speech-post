package com.example.speechdemo;

import com.vaadin.draiv.ai.ui.AiGoalBar;
import com.vaadin.draiv.ai.ui.UiAssistant;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.InputStreamResource;
import org.vaadin.webspeech.RecognitionEngine;
import org.vaadin.webspeech.RecognitionOptions;
import org.vaadin.webspeech.SpeechRecognition;
import org.vaadin.webspeech.SpeechSupport;
import org.vaadin.webspeech.SpeechSynthesis;
import org.vaadin.webspeech.SpeechToText;
import org.vaadin.webspeech.TriggerMode;
import org.vaadin.webspeech.ui.DictationButton;
import org.vaadin.webspeech.ui.LanguageSelect;
import org.vaadin.webspeech.ui.ReadAloudButton;
import org.vaadin.webspeech.ui.VoiceSelect;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;

/**
 * The browser's Web Speech API through the WebSpeech add-on: dictation into the form, the order
 * read aloud, and a choice of where the recognition runs. At the bottom, the same recognition
 * feeds a spoken request to draiv's text agent, which fills in the form.
 */
@Route("web-speech")
@PageTitle("Web Speech API")
public class WebSpeechView extends VerticalLayout {

    private final WorkOrderForm form = new WorkOrderForm();
    private final LanguageSelect language = new LanguageSelect();
    private final VoiceSelect voice = new VoiceSelect();
    private final Select<RecognitionEngine> engine = new Select<>("Recognize speech",
            e -> applyEngine(), RecognitionEngine.values());
    private final Span status = new Span();

    private final DictationButton dictateProblem = new DictationButton(form.getProblem(), options());
    private final DictationButton dictateSite = new DictationButton(form.getSite(), options()) {{
        setTriggerMode(TriggerMode.HOLD);     // push-to-talk: listens while held
        setAppend(false);                     // the spoken address replaces the value
        setIconOnly(true);
        setTexts("Hold to dictate", "Listening");
        addThemeVariants(ButtonVariant.TERTIARY);
        setActiveVariants();
    }};
    private final ReadAloudButton readAloud = new ReadAloudButton(form::summary);

    public WebSpeechView(ObjectProvider<UiAssistant> assistant,
            ObjectProvider<TranscriptionModel> transcription) {
        setMaxWidth("60em");
        add(new H2("2. The browser does it: the Web Speech API"));
        add(new Paragraph("The browser turns speech into text and text into speech; the "
                + "application only ever sees text. Dictate into the description, hold the "
                + "microphone in the address field to replace it, and read the order back."));

        engine.setItemLabelGenerator(e -> switch (e) {
            case ANY -> "wherever the browser does it (default)";
            case PREFER_ON_DEVICE -> "on this device when possible";
            case ON_DEVICE_ONLY -> "on this device only";
        });
        engine.setValue(RecognitionEngine.ANY);
        engine.setHelperText("Chrome and Edge can recognize on the device once a language pack is installed.");

        form.getSite().setSuffixComponent(dictateSite);
        add(new HorizontalLayout(language, voice, engine) {{ setWrap(true); }});
        add(new HorizontalLayout(dictateProblem, readAloud,
                new Button("Can this device do it offline?", e -> checkOnDevice()), status) {{
            setWrap(true);
            setAlignItems(FlexComponent.Alignment.CENTER);
        }});
        add(form);

        language.addValueChangeListener(e -> {
            voice.setLanguage(e.getValue());
            dictateProblem.setLang(e.getValue());
            dictateSite.setLang(e.getValue());
            readAloud.setLang(e.getValue());
        });
        voice.addValueChangeListener(e -> readAloud.setVoice(e.getValue()));

        // iOS Safari only speaks later if speech was first started inside a user gesture.
        SpeechSynthesis.prime(readAloud);

        // Firefox has no SpeechRecognition. Record there, and let the server transcribe.
        TranscriptionModel model = transcription.getIfAvailable();
        if (model != null) {
            SpeechToText fallback = (audio, contentType) -> transcribe(model, audio, contentType);
            dictateProblem.getRecognition().setServerFallback(fallback);
            dictateSite.getRecognition().setServerFallback(fallback);
        }
        for (DictationButton button : List.of(dictateProblem, dictateSite)) {
            button.getRecognition().addPhaseListener(phase -> status.setText(switch (phase) {
                case SPEECH_START -> "Hearing you…";
                case SPEECH_END, AUDIO_END -> "Recognizing…";
                default -> "";
            }));
            button.getRecognition().addEndListener(t -> status.setText(""));
        }

        UiAssistant agent = assistant.getIfAvailable();
        if (agent != null && agent.isEnabled()) {
            add(new H3("…and then let an agent act on the words"));
            add(new Paragraph("Same recognition, but the text goes to an AI agent that fills in "
                    + "the form through its inspect/apply tools. Try: \"Borealis Dairy, cooling "
                    + "unit tripping, urgent, book it for Friday\"."));
            add(new SpokenGoalBar(agent));
        }
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        SpeechRecognition.whenSupportKnown(attachEvent.getUI(), support -> {
            if (support == SpeechSupport.UNSUPPORTED && dictateProblem.getRecognition().getServerFallback() == null) {
                status.setText("This browser has no speech recognition, and no server fallback is configured.");
            }
        });
    }

    private static RecognitionOptions options() {
        return RecognitionOptions.builder().continuous(true).interimResults(true).build();
    }

    private void applyEngine() {
        for (DictationButton button : List.of(dictateProblem, dictateSite)) {
            SpeechRecognition r = button.getRecognition();
            r.setOptions(r.getOptions().toBuilder().engine(engine.getValue()).build());
        }
    }

    /** Only on a user action: the browser's availability check can crash a tab without the service. */
    private void checkOnDevice() {
        Locale lang = language.getValue() == null ? Locale.getDefault() : language.getValue();
        SpeechRecognition.checkOnDeviceAvailability(lang, availability -> {
            switch (availability) {
                case AVAILABLE -> Notification.show(lang.getDisplayLanguage() + " is installed on this device.");
                case DOWNLOADABLE -> {
                    Notification.show("A language pack can be downloaded; starting the download.");
                    SpeechRecognition.installOnDevice(lang,
                            ok -> Notification.show(ok ? "Installed." : "The download failed."));
                }
                case DOWNLOADING -> Notification.show("The language pack is downloading.");
                case UNAVAILABLE -> Notification.show("Not possible on this device in this browser.");
            }
        });
    }

    /** Runs on the upload's request thread, outside the session lock. */
    private static String transcribe(TranscriptionModel model, InputStream audio, String contentType)
            throws IOException {
        byte[] bytes = audio.readAllBytes();
        String ext = contentType != null && contentType.contains("mp4") ? "m4a" : "webm";
        return model.transcribe(new org.springframework.core.io.ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return "speech." + ext; // OpenAI detects the format from the file name
            }
        });
    }

    /**
     * draiv's goal bar with the add-on's microphone in its prompt field. When the user stops
     * talking, the spoken request runs exactly like a typed one.
     */
    static class SpokenGoalBar extends AiGoalBar {

        private static final String GOAL = """
                Fill in the work order form on screen from this spoken description: "%s". \
                Set only the fields it gives a value for. Do not save the order: the user \
                checks it and saves it.""";

        SpokenGoalBar(UiAssistant assistant) {
            super(assistant, "Fill in", GOAL);
            setPlaceholder("Say or type what the work order is about");
            setClearPromptOnSuccess(false);
            // One request at a time: listening ends at the first pause, and the goal runs.
            RecognitionOptions oneSentence = RecognitionOptions.builder()
                    .continuous(false).interimResults(true).cancelSpeechOnStart(true).build();
            DictationButton mic = new DictationButton(getPromptField(), oneSentence) {{
                setAppend(false);
                setIconOnly(true);
                setTexts("Say it", "Listening");
                addThemeVariants(ButtonVariant.TERTIARY, ButtonVariant.SMALL);
                setActiveVariants();
            }};
            getPromptField().setSuffixComponent(mic);
            mic.getRecognition().addEndListener(transcript -> {
                if (transcript != null && !transcript.isBlank()) {
                    getPromptField().setValue(transcript);
                    button().click();
                }
            });
        }
    }
}
