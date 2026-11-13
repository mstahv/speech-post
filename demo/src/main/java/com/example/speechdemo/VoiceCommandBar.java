package com.example.speechdemo;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.theme.lumo.LumoUtility;
import org.vaadin.webspeech.RecognitionEngine;
import org.vaadin.webspeech.RecognitionErrorCode;
import org.vaadin.webspeech.RecognitionOptions;
import org.vaadin.webspeech.SpeechRecognition;
import org.vaadin.webspeech.TriggerMode;

import java.util.Locale;

/**
 * Speech as a command, not as text input. The recognition session has no field: hold the button
 * (or F8 anywhere on the page), say "priority urgent and book it for Friday", and the final
 * transcript arrives in a listener on the server, where {@link VoiceCommands} turns it into
 * changes on the form.
 *
 * <p>Everything here is the application's choice, per session: the language, the engine (where
 * the audio goes), and the vocabulary the recognizer is biased towards. None of that is available
 * to the operating system's dictation, which only knows it is typing into a text field.
 */
public class VoiceCommandBar extends HorizontalLayout {

    private final SpeechRecognition recognition;
    private final Button hold = new Button("Hold to command", VaadinIcon.MICROPHONE.create());
    private final Span outcome = new Span();

    public VoiceCommandBar(WorkOrderForm form) {
        recognition = SpeechRecognition.create(this, RecognitionOptions.builder()
                .lang(Locale.ENGLISH)                     // the commands are English, whatever the UI locale
                .continuous(false)
                .interimResults(false)                    // only the final text, only to the server
                .phrases(VoiceCommands.vocabulary())      // bias: customer names, priorities, verbs
                .build());
        recognition.bindTrigger(hold, TriggerMode.HOLD);  // listens while held; Escape aborts
        recognition.setInterimResultsToServer(false);

        recognition.addActiveChangeListener(active -> {
            hold.setText(active ? "Listening…" : "Hold to command");
            if (active) {
                outcome.setText("");
            }
        });
        recognition.addEndListener(spoken -> {
            if (spoken == null || spoken.isBlank()) {
                return;
            }
            String heard = "Heard \"" + spoken.strip() + "\"";
            outcome.setText(heard + " → " + String.join(", ", VoiceCommands.applyInContext(spoken, form)));
        });
        recognition.addErrorListener(error -> {
            if (error.code() != RecognitionErrorCode.ABORTED && error.code() != RecognitionErrorCode.NO_SPEECH) {
                Notification.show("Voice command failed: " + error.code());
            }
        });

        hold.addThemeVariants(ButtonVariant.PRIMARY);
        hold.setTooltipText("Hold and say e.g. \"priority urgent and customer Borealis\", "
                + "\"book it for Friday\", \"mark done\", \"save\". F8 holds it from anywhere; "
                + "in a field, the words go into that field.");
        Span hint = new Span("or hold F8");
        hint.addClassNames(LumoUtility.TextColor.SECONDARY, LumoUtility.FontSize.SMALL);
        outcome.addClassNames(LumoUtility.FontSize.SMALL);
        setAlignItems(FlexComponent.Alignment.CENTER);
        setWrap(true);
        add(hold, hint, outcome);
    }

    /** Where the audio goes, decided by the application. */
    public void setEngine(RecognitionEngine engine) {
        recognition.setOptions(recognition.getOptions().toBuilder().engine(engine).build());
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        // A keyboard shortcut for push-to-talk: F8 held anywhere = Space held on the button, which
        // the trigger binding already understands as "hold". The field that has focus keeps it, so
        // the server knows where the words belong. Holding the button itself with the mouse takes
        // the focus away first: the button is always a command.
        hold.getElement().executeJs("""
                const button = this;
                button.addEventListener('pointerdown', () => {
                  if (document.activeElement && document.activeElement !== button) { document.activeElement.blur(); }
                });
                const forward = (type) => button.dispatchEvent(new KeyboardEvent(type, { key: ' ', bubbles: true }));
                document.addEventListener('keydown', (e) => {
                  if (e.key === 'F8' && !e.repeat) { e.preventDefault(); forward('keydown'); }
                });
                document.addEventListener('keyup', (e) => {
                  if (e.key === 'F8') { e.preventDefault(); forward('keyup'); }
                });
                """);
    }
}
