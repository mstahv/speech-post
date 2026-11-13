package com.example.speechdemo;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Push;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Three ways to talk to the same screen. {@code @Push} is needed by the text agent behind the
 * goal bar, which changes the UI from outside a browser request; the dictation, read-aloud and
 * realtime parts work without it.
 */
@SpringBootApplication
@Push
public class Application implements AppShellConfigurator {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
