package com.example.speechdemo;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.theme.lumo.LumoUtility;
import org.vaadin.webspeech.RecognitionEngine;
import org.vaadin.webspeech.RecognitionOptions;
import org.vaadin.webspeech.SpeechRecognition;
import org.vaadin.webspeech.TriggerMode;

import java.util.Locale;

/**
 * Speech as a command, not as text input. The recognition session has no field: hold the button
 * or F8 anywhere on the page, say "priority urgent and book it for Friday", and the final
 * transcript arrives in a listener on the server, where {@link VoiceCommands} turns it into
 * changes on the form.
 *
 * <p>Everything here is the application's choice, per session: the language, the engine (where
 * the audio goes), and the vocabulary the recognizer is biased towards (applied on the device,
 * where Chrome supports it). None of that is available to the operating system's dictation,
 * which only knows it is typing into a text field.
 */
public class VoiceCommandBar extends HorizontalLayout {

    private final SpeechRecognition recognition;
    private final Button hold = new Button("Hold to command", VaadinIcon.MICROPHONE.create());

    public VoiceCommandBar(WorkOrderForm form) {
        // The same session settings as the dictation buttons, which work in every browser: Safari
        // delivered nothing for a continuous=false, interimResults=false, lang="en" session while
        // the field microphones worked. The session ends when the button is released anyway, and
        // interim results stay in the browser.
        recognition = SpeechRecognition.create(this, RecognitionOptions.builder()
                .lang(Locale.US)                          // the commands are English, whatever the UI locale
                .continuous(true)
                .interimResults(true)
                .phrases(VoiceCommands.vocabulary())      // bias: customer names, priorities, verbs
                .build());
        recognition.bindTrigger(hold, TriggerMode.HOLD);  // listens while held; Escape aborts
        recognition.bindKey(Key.F8, TriggerMode.HOLD);     // the same, with F8 held anywhere on the page
        recognition.setInterimResultsToServer(false);     // only the final text reaches the server

        recognition.addActiveChangeListener(active -> {
            hold.setText(active ? "Listening…" : "Hold to command");
        });
        recognition.addEndListener(spoken -> {
            if (spoken == null || spoken.isBlank()) {
                return;
            }
            String heard = "Heard \"" + spoken.strip() + "\"";
            Notification.show(heard + " → " + String.join(", ", VoiceCommands.applyInContext(spoken, form)),
                    5000, Notification.Position.BOTTOM_START);
        });
        SpeechEventLog.report("Voice command", recognition);

        hold.addThemeVariants(ButtonVariant.PRIMARY);
        hold.setTooltipText("Hold and say e.g. \"priority urgent and customer Borealis\", "
                + "\"book it for Friday\", \"mark done\", \"save\". F8 holds it from anywhere; "
                + "in a field, the words go into that field.");
        Span hint = new Span("or hold F8 anywhere");
        hint.addClassNames(LumoUtility.TextColor.SECONDARY, LumoUtility.FontSize.SMALL);
        setAlignItems(FlexComponent.Alignment.CENTER);
        setWrap(true);
        add(hold, hint);
    }

    /** Where the audio goes, decided by the application. */
    public void setEngine(RecognitionEngine engine) {
        recognition.setOptions(recognition.getOptions().toBuilder().engine(engine).build());
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        // Holding the button with the mouse takes the focus away from any field first, so the
        // button is always a command. F8 (bound above) leaves the focus where it is, so the
        // server knows which field the words belong to.
        hold.getElement().executeJs("""
                const button = this;
                button.addEventListener('pointerdown', () => {
                  if (document.activeElement && document.activeElement !== button) { document.activeElement.blur(); }
                });
                """);
    }
}
