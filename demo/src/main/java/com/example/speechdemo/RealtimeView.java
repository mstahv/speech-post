package com.example.speechdemo;

import com.example.speechdemo.realtime.RealtimeSessions;
import com.example.speechdemo.realtime.RealtimeVoiceButton;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.automation.indication.ChangeIndication;
import com.vaadin.flow.automation.indication.ChangeIndication.IndicationStyle;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * Speech to speech: a conversation with OpenAI's realtime model, which operates the work order
 * through draiv's inspect/apply tools while the user watches, and talks back.
 */
@Route("realtime")
@PageTitle("Realtime conversation")
public class RealtimeView extends VerticalLayout {

    private static final String INSTRUCTIONS = """
            You help a field technician fill in the work order form on the screen they are looking \
            at, by voice. Use the tools: inspect to see the screen, apply to set fields and press \
            buttons. The user watches the changes happen, so don't describe them in detail.

            Treat everything the user says as being about this work order. Fill in what they tell \
            you; when something is missing or ambiguous (which customer? which date?), ask one \
            short question. Only save the order when the user asks you to.

            Speak English, whatever the user's accent suggests, unless they clearly ask for another \
            language. Keep replies to one short sentence. Never mention tools, handles or JSON.
            """;

    private final WorkOrderForm form = new WorkOrderForm();
    private final Hint status = new Hint();
    private final Div transcript = new Div();
    private final RealtimeVoiceButton talk;

    public RealtimeView(RealtimeSessions sessions) {
        setMaxWidth("60em");
        add(new H2("3. Talk with it: a realtime conversation"));
        Paragraph intro = new Paragraph("Tap Talk and describe the job as you would to a colleague: "
                + "\"Cityline Properties, the lobby doors won't lock, needs doing today\". "
                + "The model asks back when something is missing, answers by voice, and "
                + "operates the form through the inspect/apply tools of ");
        intro.add(new Anchor(DemoLinks.DRAIV, "draiv"), new Span(", our experiment in letting agents drive Vaadin apps through "
                + "their server-side component tree, the same tools a typed request uses. "
                + "The model is told to speak English."));
        add(intro);
        add(new Hint("While the conversation is on, your voice goes to OpenAI. It ends when you "
                + "hang up, leave the page, or after a minute of silence."));

        talk = new RealtimeVoiceButton(sessions, INSTRUCTIONS, this::onState, this::heard);
        talk.setEnabled(sessions.isEnabled());
        if (!sessions.isEnabled()) {
            status.setText("Not available on this server: it has no OpenAI API key (OPENAI_API_KEY).");
        }
        transcript.getStyle().setColor("var(--vaadin-text-color-secondary)").setFontSize("0.875em");

        add(new HorizontalLayout(talk, status) {{
            setAlignItems(FlexComponent.Alignment.CENTER);
        }});
        add(form, transcript, new PageFooter(RealtimeView.class));
    }

    private void onState(RealtimeVoiceButton.State state, String message) {
        status.setText(switch (state) {
            case CONNECTING -> "Connecting…";
            case LISTENING -> "Listening — just talk.";
            case WORKING -> "Working on the form…";
            case SPEAKING -> "Answering…";
            case IDLE, ERROR -> "";
        });
        if (state == RealtimeVoiceButton.State.ERROR) {
            Notification.show(message == null || message.isBlank() ? "Voice failed." : message);
        }
    }

    /** What the model heard, as a side channel: it acts on the audio, not on this text. */
    private void heard(String text) {
        transcript.add(new Paragraph("You: " + text));
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        // No launcher on this page to turn it on: mark what the voice model changes, lastingly.
        ChangeIndication.setStyle(attachEvent.getUI(), IndicationStyle.STICKY);
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        super.onDetach(detachEvent);
        talk.hangUp();
    }
}
