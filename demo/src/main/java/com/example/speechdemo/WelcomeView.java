package com.example.speechdemo;

import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

@Route("")
@PageTitle("Talking to a Vaadin app")
public class WelcomeView extends VerticalLayout {

    public WelcomeView() {
        setMaxWidth("48em");
        add(new H2("The same screen, three ways to talk to it"));
        add(new Paragraph("Every page in this demo shows the same field-service work order. "
                + "What differs is how speech gets in and out of it. The demo is hard-wired to "
                + "US English throughout: speak English, whatever language your browser or "
                + "operating system is in."));
        add(new UnorderedList(
                item(OsDictationView.class, "The operating system's dictation and voice control",
                        "Nothing in the app knows about speech. macOS, Windows, iOS and Android type "
                                + "for you and click for you, as long as the fields and buttons have "
                                + "proper labels."),
                item(WebSpeechView.class, "The Web Speech API",
                        "The browser recognizes speech and reads text aloud; the app sees text. "
                                + "Where the audio is processed is the browser's choice, increasingly "
                                + "on the device. Here through the WebSpeech add-on, and once as a "
                                + "spoken request to an AI agent that fills in the form."),
                item(RealtimeView.class, "A realtime voice conversation",
                        "Speech to speech with OpenAI's gpt-realtime over WebRTC. The model talks "
                                + "back, asks when unsure, and operates the form through draiv's "
                                + "tools while you watch.")));
        add(new Paragraph(new Anchor("https://vaadin.com/blog", "Read the post"),
                new com.vaadin.flow.component.html.Span(" that this demo was built for.")));
    }

    private static ListItem item(Class<? extends com.vaadin.flow.component.Component> view,
            String title, String text) {
        ListItem item = new ListItem(new RouterLink(title, view));
        item.add(new Paragraph(text));
        return item;
    }
}
