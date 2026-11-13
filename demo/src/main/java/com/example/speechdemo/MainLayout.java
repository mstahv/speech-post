package com.example.speechdemo;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.Layout;
import com.vaadin.flow.theme.lumo.LumoUtility;

@Layout
public class MainLayout extends AppLayout {

    public MainLayout() {
        H1 title = new H1("Talking to a Vaadin app");
        title.addClassNames(LumoUtility.FontSize.LARGE, LumoUtility.Margin.NONE);
        addToNavbar(new DrawerToggle(), title);

        SideNav nav = new SideNav();
        nav.addItem(new SideNavItem("Start here", WelcomeView.class, VaadinIcon.HOME.create()));
        nav.addItem(new SideNavItem("1. OS dictation & voice control", OsDictationView.class,
                VaadinIcon.DESKTOP.create()));
        nav.addItem(new SideNavItem("2. Web Speech API", WebSpeechView.class,
                VaadinIcon.MICROPHONE.create()));
        nav.addItem(new SideNavItem("3. Realtime conversation", RealtimeView.class,
                VaadinIcon.COMMENTS.create()));
        addToDrawer(nav);
    }
}
