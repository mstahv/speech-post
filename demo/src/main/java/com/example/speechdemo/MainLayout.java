package com.example.speechdemo;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.Layout;

@Layout
public class MainLayout extends AppLayout {

    public MainLayout() {
        addToNavbar(new DrawerToggle(), new H1("Talking to a Vaadin app") {{
            // Scales down on a phone, where the full-size heading takes two lines
            getStyle().setFontSize("clamp(1.125rem, 4.5vw, 1.5rem)").setMargin("0");
        }});
        addToDrawer(new SideNav() {{
            for (DemoPage page : DemoPage.values()) {
                addItem(new SideNavItem(page.title, page.view, page.icon.create()));
            }
        }});
    }
}
