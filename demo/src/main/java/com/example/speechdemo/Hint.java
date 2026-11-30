package com.example.speechdemo;

import com.vaadin.flow.component.html.Span;

/** Secondary, smaller text: status lines, notes. */
class Hint extends Span {

    Hint() {
        getStyle().setColor("var(--vaadin-text-color-secondary)").setFontSize("0.875em");
    }

    Hint(String text) {
        this();
        setText(text);
    }
}
