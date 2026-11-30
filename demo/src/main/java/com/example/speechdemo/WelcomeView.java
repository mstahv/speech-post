package com.example.speechdemo;

import com.vaadin.flow.component.markdown.Markdown;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteConfiguration;

@Route("")
@PageTitle("Talking to a Vaadin app")
public class WelcomeView extends VerticalLayout {

    private static final String TEXT = """
            ## The same screen, three ways to talk to it

            The demo application of the blog post [*Talking to your Vaadin app: three ways to add
            speech, and which one wins*](%1$s). It is a [Vaadin](%2$s) application: the whole UI is
            written in Java and runs on the server, and the browser shows it.

            Every page shows the same field-service work order. What differs is how speech gets in
            and out of it:

            - [The operating system's dictation and voice control](%4$s): nothing in the app knows
              about speech. macOS, Windows, iOS and Android type for you and click for you, as long
              as the fields and buttons have proper labels.
            - [The Web Speech API](%5$s): the browser recognizes speech and reads text aloud; the
              app sees text. Through the WebSpeech add-on, and once as a spoken request to an AI
              agent that fills in the form.
            - [A realtime voice conversation](%6$s): speech to speech with OpenAI's gpt-realtime.
              The model talks back, asks when unsure, and operates the form while you watch.

            ### Before you start

            - A microphone, and permission to use it when the browser asks (pages 2 and 3).
            - Chrome, Edge, Safari, or Firefox 160 or newer, for page 2.
            - Speak English. The demo listens for US English, whatever language your browser or
              operating system is in.

            ### Where your voice goes

            - Page 1: to your operating system's dictation. The app only gets the typed text.
            - Page 2: the browser decides. Chrome and Edge send the audio to Google and Microsoft
              unless recognition on the device is available (Settings on that page checks); Safari
              and Firefox keep it on the device where they can.
            - Page 3: to OpenAI, for the conversation.

            The demo keeps no recordings. What you say reaches this server as text, the same way
            typing would, and may appear in its log.

            The source code is [on GitHub](%3$s), and every page links to its own.
            """;

    public WelcomeView() {
        setMaxWidth("48em");
        RouteConfiguration routes = RouteConfiguration.forApplicationScope();
        add(new Markdown(TEXT.formatted(DemoLinks.POST, DemoLinks.VAADIN, DemoLinks.REPOSITORY,
                routes.getUrl(OsDictationView.class), routes.getUrl(WebSpeechView.class),
                routes.getUrl(RealtimeView.class))));
        add(new PageFooter(WelcomeView.class));
    }
}
