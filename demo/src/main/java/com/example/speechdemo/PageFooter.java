package com.example.speechdemo;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.AnchorTarget;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.router.RouterLink;

/**
 * The end of every page: the previous and the next page in reading order, and the source of the
 * page itself. On a phone the menu is behind the drawer toggle, so this is how one moves on.
 */
class PageFooter extends HorizontalLayout {

    PageFooter(Class<? extends Component> view) {
        setWidthFull();
        setWrap(true);
        setAlignItems(FlexComponent.Alignment.BASELINE);
        getStyle().setMarginTop("var(--vaadin-gap-l, 1.5rem)")
                .setPaddingTop("var(--vaadin-gap-m, 1rem)")
                .setBorderTop("1px solid var(--vaadin-border-color-secondary, rgba(128, 128, 128, 0.25))");
        DemoPage page = DemoPage.of(view);
        DemoPage[] pages = DemoPage.values();
        if (page.ordinal() > 0) {
            DemoPage previous = pages[page.ordinal() - 1];
            add(new RouterLink("← " + previous.title, previous.view));
        }
        if (page.ordinal() < pages.length - 1) {
            DemoPage next = pages[page.ordinal() + 1];
            add(new RouterLink("Next: " + next.title + " →", next.view));
        }
        Anchor source = new Anchor(DemoLinks.sourceOf(view), "Source of this page", AnchorTarget.BLANK);
        source.getStyle().setMarginLeft("auto");
        add(source);
    }
}
