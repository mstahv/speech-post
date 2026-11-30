package com.example.speechdemo;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.AnchorTarget;
import com.vaadin.flow.component.html.Emphasis;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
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
        add(new Paragraph(new Span("The demo application of the blog post "),
                new Anchor(DemoLinks.POST, new Emphasis("Talking to your Vaadin app: three ways to "
                        + "add speech, and which one wins")),
                new Span(". It is a "), new Anchor(DemoLinks.VAADIN, "Vaadin"),
                new Span(" application: the whole UI is written in Java and runs on the server, "
                        + "and the browser shows it.")));
        add(new Paragraph("Every page shows the same field-service work order. What differs is how "
                + "speech gets in and out of it:"));
        add(new UnorderedList(
                item(OsDictationView.class, "The operating system's dictation and voice control",
                        "Nothing in the app knows about speech. macOS, Windows, iOS and Android type "
                                + "for you and click for you, as long as the fields and buttons have "
                                + "proper labels."),
                item(WebSpeechView.class, "The Web Speech API",
                        "The browser recognizes speech and reads text aloud; the app sees text. "
                                + "Through the WebSpeech add-on, and once as a spoken request to an AI "
                                + "agent that fills in the form."),
                item(RealtimeView.class, "A realtime voice conversation",
                        "Speech to speech with OpenAI's gpt-realtime. The model talks back, asks when "
                                + "unsure, and operates the form while you watch.")));

        add(new H3("Before you start"));
        add(new UnorderedList(
                new ListItem("A microphone, and permission to use it when the browser asks "
                        + "(pages 2 and 3)."),
                new ListItem("Chrome, Edge, Safari, or Firefox 160 or newer, for page 2."),
                new ListItem("Speak English. The demo listens for US English, whatever language "
                        + "your browser or operating system is in.")));

        add(new H3("Where your voice goes"));
        add(new UnorderedList(
                new ListItem("Page 1: to your operating system's dictation. The app only gets the "
                        + "typed text."),
                new ListItem("Page 2: the browser decides. Chrome and Edge send the audio to Google "
                        + "and Microsoft unless recognition on the device is available (Settings on "
                        + "that page checks); Safari and Firefox keep it on the device where they can."),
                new ListItem("Page 3: to OpenAI, for the conversation.")));
        add(new Paragraph("The demo keeps no recordings. What you say reaches this server as text, "
                + "the same way typing would, and may appear in its log."));

        add(new Paragraph(new Span("The source code is "),
                new Anchor(DemoLinks.REPOSITORY, "on GitHub", AnchorTarget.BLANK),
                new Span(", and every page links to its own.")));
        add(new PageFooter(WelcomeView.class));
    }

    private static ListItem item(Class<? extends Component> view, String title, String text) {
        ListItem item = new ListItem(new RouterLink(title, view));
        item.add(new Paragraph(text));
        return item;
    }
}
