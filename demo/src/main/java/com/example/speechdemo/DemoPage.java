package com.example.speechdemo;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.icon.VaadinIcon;

/** The pages of the demo, in reading order: the menu and the page footers are built from this. */
enum DemoPage {
    START(WelcomeView.class, "Start here", VaadinIcon.HOME),
    OS(OsDictationView.class, "1. OS dictation & voice control", VaadinIcon.DESKTOP),
    WEB_SPEECH(WebSpeechView.class, "2. Web Speech API", VaadinIcon.MICROPHONE),
    REALTIME(RealtimeView.class, "3. Realtime conversation", VaadinIcon.COMMENTS);

    final Class<? extends Component> view;
    final String title;
    final VaadinIcon icon;

    DemoPage(Class<? extends Component> view, String title, VaadinIcon icon) {
        this.view = view;
        this.title = title;
        this.icon = icon;
    }

    static DemoPage of(Class<? extends Component> view) {
        for (DemoPage page : values()) {
            if (page.view == view) {
                return page;
            }
        }
        throw new IllegalArgumentException(view + " is not a demo page");
    }
}
