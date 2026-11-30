package com.example.speechdemo;

import com.vaadin.flow.component.Component;

/** Where the demo points to: the blog post, the source code, Vaadin. In one place. */
final class DemoLinks {

    // TODO: the post's address once it is published
    static final String POST = "https://vaadin.com/blog";
    static final String REPOSITORY = "https://github.com/mstahv/speech-post";
    static final String VAADIN = "https://vaadin.com";
    static final String DRAIV = "https://vaadin.com/blog/driving-vaadin-apps-with-macros-automation-and-ai";

    private static final String SOURCES = REPOSITORY + "/blob/main/demo/src/main/java/";

    private DemoLinks() {
    }

    /** The source file of a view on GitHub. */
    static String sourceOf(Class<? extends Component> view) {
        return SOURCES + view.getName().replace('.', '/') + ".java";
    }
}
