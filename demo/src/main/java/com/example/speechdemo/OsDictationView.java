package com.example.speechdemo;

import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * No speech code at all. The operating system dictates into whichever field has focus and, with
 * voice control switched on, clicks buttons by their visible label. The only thing the application
 * contributes is good semantics: every field has a label, the button says what it does.
 */
@Route("os")
@PageTitle("OS dictation & voice control")
public class OsDictationView extends VerticalLayout {

    public OsDictationView() {
        setMaxWidth("60em");
        add(new H2("1. The operating system does it"));
        add(new Paragraph("This page contains no speech code. Focus a field, start your "
                + "system's dictation, and talk. Switch on voice control and say "
                + "\"Click Save work order\"."));
        add(new WorkOrderForm());

        add(new Details("macOS", new Pre("""
                Dictation:     System Settings › Keyboard › Dictation. Press the 🎤 key (or fn twice).
                               Processed on the device for most languages; the first use downloads a model.
                Voice Control: System Settings › Accessibility › Voice Control.
                               "Click Save work order", "Show numbers" then "Click 3", "Show names".
                """)) {{ setOpened(true); }});
        add(new Details("Windows 11", new Pre("""
                Voice typing:  Win + H in any text field.
                Voice Access:  Settings › Accessibility › Speech › Voice access.
                               "Click Save work order", "Show numbers", "Show grid".
                """)));
        add(new Details("iOS / iPadOS and Android", new Pre("""
                The microphone key on the keyboard dictates into the focused field.
                iOS: Settings › Accessibility › Voice Control. Android: Voice Access app.
                """)));
        add(new Paragraph("What the application has to get right: visible labels on fields and "
                + "buttons (voice control clicks by name), a sensible tab order, and no custom "
                + "widgets that swallow keyboard input. Vaadin's components do this out of the box."));
        add(new PageFooter(OsDictationView.class));
    }
}
