package com.example.speechdemo;

import com.vaadin.draiv.ai.ui.AiGoalBar;
import com.vaadin.draiv.ai.ui.UiAssistant;
import com.vaadin.flow.component.AttachEvent;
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
import org.vaadin.webspeech.SpeechRecognition;
import org.vaadin.webspeech.SpeechSupport;
import org.vaadin.webspeech.SpeechSynthesis;
import org.vaadin.webspeech.SpeechToText;
import org.vaadin.webspeech.TriggerMode;
import org.vaadin.webspeech.ui.DictationButton;
import org.vaadin.webspeech.ui.LanguageSelect;
import org.vaadin.webspeech.ui.ReadAloudButton;
import org.vaadin.webspeech.ui.VoiceSelect;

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

    private final DictationButton dictateProblem = new DictationButton(form.getProblem());
    private final DictationButton dictateSite = new DictationButton(form.getSite()) {{
        setTriggerMode(TriggerMode.HOLD);     // push-to-talk: listens while held
        setAppend(false);                     // the spoken address replaces the value
        setIconOnly(true);
        setTexts("Hold to dictate", "Listening");
        addThemeVariants(ButtonVariant.TERTIARY);
        setActiveVariants();
    }};
    private final ReadAloudButton readAloud = new ReadAloudButton(form::summary);
    private final VoiceCommandBar commands = new VoiceCommandBar(form);

    public WebSpeechView(ObjectProvider<UiAssistant> assistant,
            ObjectProvider<TranscriptionModel> transcription) {
        setMaxWidth("60em");
        add(new H2("2. The browser does it: the Web Speech API"));
        add(new Paragraph("The browser turns speech into text and text into speech; the "
                + "application only ever sees text. Dictate into the description, hold the "
                + "microphone in the address field to replace it, and read the order back."));

        engine.setItemLabelGenerator(e -> switch (e) {
            case ANY -> "wherever the browser does it (default)";
            case PREFER_ON_DEVICE -> "on this device when possible, else the browser's cloud";
            case ON_DEVICE_ONLY -> "on this device only";
            case ON_DEVICE_OR_SERVER -> "on this device, else our own server";
            case SERVER -> "always our own server";
        });
        engine.setValue(RecognitionEngine.ANY);
        engine.setHelperText("Chrome and Edge can recognize on the device once a language pack "
                + "is installed. \"Our own server\" records and transcribes with Spring AI.");

        form.getSite().setSuffixComponent(dictateSite);
        add(new HorizontalLayout(language, voice, engine) {{ setWrap(true); }});
        add(new HorizontalLayout(dictateProblem, readAloud,
                new Button("Can this device do it offline?", e -> checkOnDevice()), status) {{
            setWrap(true);
            setAlignItems(FlexComponent.Alignment.CENTER);
        }});
        add(form);

        add(new H3("Speech as a command, not as text"));
        add(new Paragraph("No field involved: the final transcript arrives in a listener on the "
                + "server, and a dozen regular expressions turn it into changes on the form. The "
                + "recognizer is biased towards this screen's vocabulary (the customer names, the "
                + "priorities, the verbs), and the language and the engine are the application's "
                + "choice. Try \"priority urgent and customer Borealis\", \"book it for Friday\", "
                + "\"mark done\", \"save\"."));
        add(commands);

        language.addValueChangeListener(e -> {
            voice.setLanguage(e.getValue());
            dictateProblem.setLang(e.getValue());
            dictateSite.setLang(e.getValue());
            readAloud.setLang(e.getValue());
        });
        voice.addValueChangeListener(e -> readAloud.setVoice(e.getValue()));

        // iOS Safari only speaks later if speech was first started inside a user gesture.
        SpeechSynthesis.prime(readAloud);

        // Firefox has no SpeechRecognition, and the SERVER engines never use the browser's:
        // the browser records, and Spring AI transcribes on the server.
        TranscriptionModel model = transcription.getIfAvailable();
        if (model != null) {
            SpeechToText fallback = recording -> model.transcribe(
                    new InputStreamResource(recording.audio()) {
                        @Override
                        public String getFilename() {
                            return recording.fileName(); // OpenAI needs the format in the name
                        }
                    });
            dictateProblem.getRecognition().setServerFallback(fallback);
            dictateSite.getRecognition().setServerFallback(fallback);
            commands.setServerFallback(fallback);
        }
        for (DictationButton button : List.of(dictateProblem, dictateSite)) {
            button.getRecognition().addPhaseListener(phase -> status.setText(switch (phase) {
                case SPEECH_START -> "Hearing you…";
                case SPEECH_END, AUDIO_END -> "Recognizing…";
                default -> "";
            }));
            button.getRecognition().addEndListener(t -> status.setText(""));
        }

        add(new H3("…and then let an agent act on the words"));
        add(new Paragraph("Same recognition, but the text goes to an AI agent that fills in "
                + "the form through its inspect/apply tools. Try: \"Borealis Dairy, cooling "
                + "unit tripping, urgent, book it for Friday\"."));
        UiAssistant agent = assistant.getIfAvailable();
        if (agent != null) {
            SpokenGoalBar bar = new SpokenGoalBar(agent);
            bar.setEnabled(agent.isEnabled());
            add(bar);
            if (!agent.isEnabled()) {
                add(disabledNote(agent.disabledReason()));
            }
        } else {
            add(disabledNote("AI is off: no AI provider is configured. Set OPENAI_API_KEY and restart."));
        }
    }

    private static Span disabledNote(String reason) {
        Span note = new Span(reason);
        note.addClassNames(com.vaadin.flow.theme.lumo.LumoUtility.TextColor.SECONDARY,
                com.vaadin.flow.theme.lumo.LumoUtility.FontSize.SMALL);
        return note;
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        SpeechRecognition.whenSupportKnown(attachEvent.getUI(), support -> {
            if (support == SpeechSupport.UNSUPPORTED
                    && dictateProblem.getRecognition().getServerFallback() == null) {
                status.setText("This browser has no speech recognition, and no server fallback is configured.");
            }
        });
    }

    private void applyEngine() {
        for (DictationButton button : List.of(dictateProblem, dictateSite)) {
            SpeechRecognition r = button.getRecognition();
            r.setOptions(r.getOptions().toBuilder().engine(engine.getValue()).build());
        }
        commands.setEngine(engine.getValue());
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

    /**
     * draiv's goal bar with the add-on's microphone in its prompt field. The microphone listens
     * for one request; when the user pauses, the spoken request runs exactly like a typed one.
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
            DictationButton mic = new DictationButton(getPromptField()) {{
                setContinuous(false);   // one request: a pause ends the session
                setAppend(false);
                setIconOnly(true);
                setTexts("Say it", "Listening");
                addThemeVariants(ButtonVariant.TERTIARY, ButtonVariant.SMALL);
                setActiveVariants();
            }};
            getPromptField().setSuffixComponent(mic);
            // The prompt already has its final value when the end listener runs.
            mic.getRecognition().addEndListener(text -> {
                if (!getPromptField().getValue().isBlank()) {
                    button().click();
                }
            });
        }

        /** The bar is a Composite without HasEnabled; disabling the layout disables the parts. */
        void setEnabled(boolean enabled) {
            getContent().setEnabled(enabled);
        }
    }
}
