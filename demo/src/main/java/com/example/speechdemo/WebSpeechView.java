package com.example.speechdemo;

import com.vaadin.draiv.ai.ui.AiGoalBar;
import com.vaadin.draiv.ai.ui.UiAssistant;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.OrderedList;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.theme.lumo.LumoUtility;
import org.springframework.beans.factory.ObjectProvider;
import org.vaadin.webspeech.RecognitionEngine;
import org.vaadin.webspeech.SpeechRecognition;
import org.vaadin.webspeech.SpeechSupport;
import org.vaadin.webspeech.SpeechSynthesis;
import org.vaadin.webspeech.TriggerMode;
import org.vaadin.webspeech.ui.DictationButton;
import org.vaadin.webspeech.ui.ReadAloudButton;

import java.util.List;

/**
 * The browser's Web Speech API through the WebSpeech add-on, arranged as the things only the
 * application can do: a microphone in a field, speech as a command, reading back, and a spoken
 * request to an agent. The settings (language, voice, where the audio goes) sit in a dialog.
 */
@Route("web-speech")
@PageTitle("Web Speech API")
public class WebSpeechView extends VerticalLayout {

    private final WorkOrderForm form = new WorkOrderForm();
    private final Span status = new Span();

    /** Push-to-talk in the address field: the spoken address replaces the value. */
    private final DictationButton dictateSite = new DictationButton(form.getSite()) {{
        setTriggerMode(TriggerMode.HOLD);
        setAppend(false);
        setIconOnly(true);
        setTexts("Hold to dictate the address", "Listening");
        addThemeVariants(ButtonVariant.TERTIARY);
        setActiveVariants();
    }};
    /** Tap to dictate into the description, tap again to stop; the text is appended. */
    private final DictationButton dictateProblem = new DictationButton(form.getProblem()) {{
        setIconOnly(true);
        setTexts("Dictate into the description", "Stop dictating");
        addThemeVariants(ButtonVariant.TERTIARY);
        setActiveVariants();
    }};
    private final ReadAloudButton readAloud = new ReadAloudButton(form::summary);
    private final VoiceCommandBar commands = new VoiceCommandBar(form);
    private SpokenGoalBar goalBar;
    private final SpeechSettingsDialog settings = new SpeechSettingsDialog(
            lang -> {
                dictateSite.setLang(lang);
                dictateProblem.setLang(lang);
                readAloud.setLang(lang);
                if (goalBar != null) {
                    goalBar.setLang(lang);
                }
            },
            readAloud::setVoice,
            this::applyEngine);

    public WebSpeechView(ObjectProvider<UiAssistant> assistant) {
        setMaxWidth("60em");
        add(new SpeechEventLog()); // first: it wraps the browser API before the add-on loads
        add(new H2("2. The browser does it: the Web Speech API"));
        add(new Paragraph("Here the application owns the microphone. Four things the operating "
                + "system's dictation cannot do for it. Note that the first three involve no "
                + "language model: the browser turns speech into text, and plain application "
                + "code acts on it, so a command has to be said the way the code expects. Only "
                + "the fourth, the agent, takes a free-form sentence. Everything on this page "
                + "listens for US English, whatever your browser's language (Settings changes "
                + "it for the microphones, the commands stay English)."));
        add(new TryList());

        form.getSite().setSuffixComponent(dictateSite);
        form.getProblem().setSuffixComponent(dictateProblem);

        Button openSettings = new Button("Settings", VaadinIcon.COG.create(), e -> settings.open());
        openSettings.addThemeVariants(ButtonVariant.TERTIARY);
        status.addClassNames(LumoUtility.TextColor.SECONDARY, LumoUtility.FontSize.SMALL);
        add(new HorizontalLayout(commands, readAloud, openSettings, status) {{
            setWrap(true);
            setAlignItems(FlexComponent.Alignment.CENTER);
            setWidthFull();
        }});
        add(form);

        // iOS Safari only speaks later if speech was first started inside a user gesture.
        SpeechSynthesis.prime(readAloud);
        SpeechEventLog.report("Site address", dictateSite.getRecognition());
        SpeechEventLog.report("Description", dictateProblem.getRecognition());
        for (DictationButton button : List.of(dictateProblem, dictateSite)) {
            button.getRecognition().addPhaseListener(phase -> status.setText(switch (phase) {
                case SPEECH_START -> "Hearing you…";
                case SPEECH_END, AUDIO_END -> "Recognizing…";
                default -> "";
            }));
            button.getRecognition().addEndListener(t -> status.setText(""));
        }

        add(new H3("4. …and let an agent act on the words"));
        add(new Paragraph("The same recognition, but the sentence goes to an AI agent that fills "
                + "in the form through draiv's inspect/apply tools, so the wording is free. Say or "
                + "type a whole job: \"Borealis Dairy, cooling unit tripping, urgent, book it for "
                + "Friday\", or \"the Duo bakery oven again, same as last week, Monday is fine\"."));
        UiAssistant agent = assistant.getIfAvailable();
        if (agent != null) {
            goalBar = new SpokenGoalBar(agent);
            goalBar.setLang(settings.getLanguage());   // the same language as the other microphones
            goalBar.setEnabled(agent.isEnabled());
            add(goalBar);
            if (!agent.isEnabled()) {
                add(disabledNote(agent.disabledReason()));
            }
        } else {
            add(disabledNote("AI is off: no AI provider is configured. Set OPENAI_API_KEY and restart."));
        }
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        // Chrome, Edge, Safari and Firefox (160+) recognize speech. For a browser that does not,
        // the add-on can record and let the server transcribe; this demo keeps to the browser.
        SpeechRecognition.whenSupportKnown(attachEvent.getUI(), support -> {
            if (support == SpeechSupport.UNSUPPORTED) {
                status.setText("This browser has no speech recognition. "
                        + "Chrome, Edge, Safari and Firefox 160 or newer do.");
            }
        });
    }

    private void applyEngine(RecognitionEngine engine) {
        for (DictationButton button : List.of(dictateProblem, dictateSite)) {
            SpeechRecognition r = button.getRecognition();
            r.setOptions(r.getOptions().toBuilder().engine(engine).build());
        }
        commands.setEngine(engine);
    }

    private static Span disabledNote(String reason) {
        Span note = new Span(reason);
        note.addClassNames(LumoUtility.TextColor.SECONDARY, LumoUtility.FontSize.SMALL);
        return note;
    }

    /** What to try, in the order the page is built. */
    static class TryList extends Div {
        TryList() {
            OrderedList list = new OrderedList(
                    item("Hold the microphone in the Site address field, say an address, let go.",
                            "Push-to-talk that replaces one value; Escape puts the old one back. "
                                    + "Hold F8 instead while you are in any field."),
                    item("With nothing focused, hold F8 (or Hold to command) and say "
                            + "\"priority urgent and customer Borealis, book it for Friday\".",
                            "Speech as a command: no field, the words reach a listener on the server, "
                                    + "and a dozen regular expressions change the form. Exact wording: "
                                    + "\"priority high\", \"customer Duo\", \"book it for Monday\", "
                                    + "\"mark done\", \"save\". The recognizer is biased towards this "
                                    + "screen's vocabulary."),
                    item("Press Read aloud.",
                            "The browser speaks the order with the voices the OS already has."),
                    item("Say a whole job into the agent's field at the bottom, in your own words.",
                            "The sentence becomes a goal for an AI agent that fills in the form; "
                                    + "no fixed wording needed."));
            list.addClassNames(LumoUtility.Margin.NONE, LumoUtility.Padding.Left.LARGE);
            add(list);
            addClassNames(LumoUtility.Background.CONTRAST_5, LumoUtility.BorderRadius.MEDIUM,
                    LumoUtility.Padding.MEDIUM);
            setWidthFull();
        }

        private static ListItem item(String action, String why) {
            Span what = new Span(action);
            what.addClassNames(LumoUtility.FontWeight.SEMIBOLD);
            Span explain = new Span(" " + why);
            explain.addClassNames(LumoUtility.TextColor.SECONDARY);
            return new ListItem(what, explain);
        }
    }

    /**
     * draiv's goal bar with the add-on's microphone in its prompt field. The microphone listens
     * until tapped again, so a pause mid-sentence changes nothing; the request runs when the
     * dictation really ends, or earlier on Enter or the button, which also stops the listening.
     */
    static class SpokenGoalBar extends AiGoalBar {

        private static final String GOAL = """
                Fill in the work order form on screen from this spoken description: "%s". \
                Set only the fields it gives a value for. Do not save the order: the user \
                checks it and saves it.""";

        private static final String DICTATED_NOTE = " (The description was dictated through speech "
                + "recognition, so a word or a name may be misheard: interpret it leniently and match "
                + "names approximately.)";

        private final DictationButton mic = new DictationButton(getPromptField()) {{
            setAppend(false);
            setIconOnly(true);
            setTexts("Say it: tap to listen until tapped again, hold to talk", "Listening, tap to finish");
            addThemeVariants(ButtonVariant.TERTIARY, ButtonVariant.SMALL);
            setActiveVariants();
        }};
        private boolean running;
        /** What the last dictation produced, to tell the agent the text came from speech. */
        private String dictated;

        SpokenGoalBar(UiAssistant assistant) {
            super(assistant, "Fill in", GOAL);
            setPlaceholder("Say or type what the work order is about");
            setClearPromptOnSuccess(false);
            getPromptField().setSuffixComponent(mic);
            SpeechEventLog.report("Agent request", mic.getRecognition());
            // The prompt already has its final value when the end listener runs.
            mic.getRecognition().addEndListener(text -> {
                dictated = text == null || text.isBlank() ? null : getPromptField().getValue();
                if (!running && !getPromptField().getValue().isBlank()) {
                    button().click();
                }
            });
        }

        /** A dictated request carries a note for the agent; an edited one does not. */
        @Override
        protected String resolveGoal() {
            String goal = super.resolveGoal();
            if (dictated != null && dictated.equals(getPromptField().getValue())) {
                goal += DICTATED_NOTE;
            }
            org.slf4j.LoggerFactory.getLogger("speech.goal").info("goal: {}", goal);
            return goal;
        }

        void setLang(java.util.Locale lang) {
            mic.setLang(lang);
        }

        @Override
        protected void onBusyChanged(boolean busy) {
            super.onBusyChanged(busy);
            running = busy;
        }

        /**
         * Enter or the button while still listening means "that's all": the dictated text is
         * only in the browser until the session ends, so the browser finishes the session first
         * (a tap on the microphone), and the end listener above runs the request.
         */
        @Override
        protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
            super.onAttach(attachEvent);
            getElement().executeJs("""
                    const prompt = $0, mic = $1, button = $2;
                    const listening = () => /Listening/.test(mic.getAttribute('aria-label') || mic.textContent || '');
                    // Tap or hold on the microphone (the add-on binds a plain toggle): listening
                    // starts on the press; a short tap leaves it on until the next tap, a longer
                    // press is push-to-talk and stops on release. The press does the toggling, so
                    // the browser's own click after the release is swallowed.
                    let pressedAt = 0, synthetic = false, swallowUntil = 0;
                    const toggle = () => { synthetic = true; try { mic.click(); } finally { synthetic = false; } };
                    mic.addEventListener('pointerdown', (e) => {
                      if (e.button !== 0 || listening() || mic.hasAttribute('disabled')) { pressedAt = 0; return; }
                      pressedAt = Date.now();
                      try { mic.setPointerCapture(e.pointerId); } catch (ignored) { }
                      toggle();
                    });
                    mic.addEventListener('pointerup', () => {
                      if (!pressedAt) { return; }
                      if (Date.now() - pressedAt > 400) { toggle(); }   // held: push-to-talk ends here
                      pressedAt = 0;
                      swallowUntil = Date.now() + 300;   // only the click that follows this release
                    });
                    mic.parentElement.addEventListener('click', (e) => {
                      if (mic.contains(e.target) && !synthetic && Date.now() < swallowUntil) {
                        swallowUntil = 0;
                        e.stopPropagation();
                      }
                    }, true);
                    prompt.addEventListener('keydown', (e) => {
                      if (e.key === 'Enter' && listening()) { e.stopPropagation(); e.preventDefault(); mic.click(); }
                    });
                    button.parentElement.addEventListener('click', (e) => {
                      // the click lands on the button's icon or text as often as on the button
                      if (button.contains(e.target) && listening()) { e.stopPropagation(); mic.click(); }
                    }, true);
                    """, getPromptField().getElement(), mic.getElement(), button().getElement());
        }
    }
}
