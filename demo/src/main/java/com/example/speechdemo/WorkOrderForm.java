package com.example.speechdemo;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Focusable;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;

/**
 * The one screen every view in this demo talks to: a field-service work order. Plain Vaadin
 * components with proper labels, which is all the operating system's voice control needs, and all
 * an AI agent driving the UI through draiv needs.
 */
public class WorkOrderForm extends FormLayout {

    public static final List<String> CUSTOMERS = List.of("Acme Logistics", "Borealis Dairy",
            "Cityline Properties", "Duo Bakery", "Eastport Marina");
    public static final List<String> PRIORITIES = List.of("Low", "Normal", "High", "Urgent");

    private final ComboBox<String> customer = new ComboBox<>("Customer", CUSTOMERS);
    private final TextField site = new TextField("Site address");
    private final TextArea problem = new TextArea("Problem description");
    private final Select<String> priority = new Select<>();
    private final DatePicker scheduled = new DatePicker("Scheduled for");
    private final TextField parts = new TextField("Parts used");
    private final Checkbox completed = new Checkbox("Work completed");
    private final Button save = new Button("Save work order", e -> save());
    private Component focused;

    public WorkOrderForm() {
        priority.setLabel("Priority");
        priority.setItems(PRIORITIES);
        priority.setValue("Normal");
        problem.setMinHeight("8em");
        problem.setPlaceholder("What is wrong, and what was done about it");
        parts.setPlaceholder("e.g. 2 x fuse 10 A, thermostat");
        // Speech can land in a field that still has the focus (F8), so the server must know what
        // the user typed or cleared before that: the default mode only sends the value on blur.
        // LAZY sends it after a short pause in typing, which is always before a spoken sentence ends.
        site.setValueChangeMode(ValueChangeMode.LAZY);
        problem.setValueChangeMode(ValueChangeMode.LAZY);
        parts.setValueChangeMode(ValueChangeMode.LAZY);
        scheduled.setValue(LocalDate.now().plusDays(1));
        save.addThemeVariants(ButtonVariant.PRIMARY);

        setResponsiveSteps(new ResponsiveStep("0", 1), new ResponsiveStep("600px", 2));
        add(customer, site);
        add(problem, 2);
        add(priority, scheduled, parts, completed);
        add(save, 2);
        track(customer);
        track(site);
        track(problem);
        track(priority);
        track(scheduled);
        track(parts);
        track(completed);
    }

    /** The server follows the focus, so speech can mean "into this field" when there is one. */
    private <T extends Component & Focusable<T>> void track(T field) {
        field.addFocusListener(e -> focused = field);
        field.addBlurListener(e -> {
            if (focused == field) {
                focused = null;
            }
        });
    }

    /** The field the user is in, or {@code null}. */
    public Component getFocused() {
        return focused;
    }

    public ComboBox<String> getCustomer() {
        return customer;
    }

    public TextField getSite() {
        return site;
    }

    public TextArea getProblem() {
        return problem;
    }

    public Select<String> getPriority() {
        return priority;
    }

    public DatePicker getScheduled() {
        return scheduled;
    }

    public TextField getParts() {
        return parts;
    }

    public Checkbox getCompleted() {
        return completed;
    }

    public Button getSaveButton() {
        return save;
    }

    /** A spoken summary of the order, for reading aloud. */
    public String summary() {
        String when = scheduled.getValue() == null ? "no date"
                : scheduled.getValue().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG));
        return "Work order for %s at %s, priority %s, scheduled for %s. %s%s".formatted(
                blankTo(customer.getValue(), "no customer"), blankTo(site.getValue(), "no address"),
                priority.getValue(), when, blankTo(problem.getValue(), "No description."),
                completed.getValue() ? " The work is completed." : "");
    }

    private void save() {
        Notification.show("Saved: " + summary(), 5000, Notification.Position.BOTTOM_START);
    }

    private static String blankTo(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
