package com.example.speechdemo;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.function.SerializableConsumer;
import org.vaadin.webspeech.RecognitionEngine;
import org.vaadin.webspeech.SpeechRecognition;
import org.vaadin.webspeech.Voice;
import org.vaadin.webspeech.ui.LanguageSelect;
import org.vaadin.webspeech.ui.VoiceSelect;

import java.util.Locale;

/**
 * The knobs the application turns for its users: the spoken language, the voice that reads
 * aloud, and where the audio is recognized. Out of the way in a dialog, because a user of the
 * real application would never see them; the application decides.
 */
public class SpeechSettingsDialog extends Dialog {

    private final LanguageSelect language = new LanguageSelect();
    private final VoiceSelect voice = new VoiceSelect();
    private final Select<RecognitionEngine> engine = new Select<>();

    public SpeechSettingsDialog(SerializableConsumer<Locale> onLanguage, SerializableConsumer<Voice> onVoice,
            SerializableConsumer<RecognitionEngine> onEngine) {
        setHeaderTitle("Speech settings");
        engine.setLabel("Recognize speech");
        engine.setItems(RecognitionEngine.ANY, RecognitionEngine.PREFER_ON_DEVICE, RecognitionEngine.ON_DEVICE_ONLY);
        engine.setItemLabelGenerator(e -> switch (e) {
            case ANY -> "wherever the browser does it (its vendor's cloud, usually)";
            case PREFER_ON_DEVICE -> "on this device when possible, else the browser's cloud";
            case ON_DEVICE_ONLY -> "on this device only";
            default -> e.name();
        });
        engine.setValue(RecognitionEngine.ANY);
        engine.setHelperText("Chrome, Edge and Firefox recognize on the device when asked and a language "
                + "pack is installed; the first on-device request downloads it. Safari decides on its "
                + "own: on the device whenever it can for the language, else Apple's service.");
        engine.setWidthFull();
        language.setWidthFull();
        voice.setWidthFull();

        language.addValueChangeListener(e -> {
            voice.setLanguage(e.getValue());
            onLanguage.accept(e.getValue());
        });
        // The demo is in English. Without this the add-on would preselect the browser's locale,
        // and a Finnish browser would have English speech recognized as Finnish.
        language.setValue(Locale.US);
        voice.addValueChangeListener(e -> onVoice.accept(e.getValue()));
        engine.addValueChangeListener(e -> onEngine.accept(e.getValue()));

        add(new VerticalLayout(
                new Paragraph("In a real application these are the application's decisions, "
                        + "per field if need be. Here you get to turn the knobs. If a session "
                        + "listens but nothing happens, every browser event is in the browser "
                        + "console (prefix [speech]) and in the server log (speech.browser)."),
                language, voice, engine,
                new Button("Can this device recognize the language offline?", e -> checkOnDevice())) {{
            setPadding(false);
            setWidth("28em");
        }});
        getFooter().add(new Button("Close", e -> close()));
    }

    public Locale getLanguage() {
        return language.getValue() == null ? Locale.getDefault() : language.getValue();
    }

    /** Only on a user action: the browser's availability check can crash a tab without the service. */
    private void checkOnDevice() {
        Locale lang = getLanguage();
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
}
