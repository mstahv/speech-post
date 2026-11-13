package com.example.speechdemo;

import com.vaadin.flow.component.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A handful of spoken commands for the work order, interpreted on the server with no language
 * model: "priority urgent", "customer Borealis", "book it for Friday", "mark done", "parts two
 * fuses", "save". Several in one breath, joined with "and" or a pause.
 *
 * <p>This is deliberately dumb. The point is that recognized speech is just a string arriving in
 * a listener on the server, and what happens next is ordinary application code: it can set any
 * field, open a dialog, navigate, or press a button, and it never needed a text field.
 */
public final class VoiceCommands {

    private static final Pattern PRIORITY = Pattern.compile("^(?:set )?priority(?: to)? (low|normal|high|urgent)$");
    private static final Pattern CUSTOMER = Pattern.compile("^(?:customer|for) (.+)$");
    private static final Pattern SCHEDULE = Pattern.compile("^(?:schedule|book)(?: it)?(?: for| on)? (.+)$");
    private static final Pattern DONE = Pattern.compile("^(?:mark(?: as)? )?(?:done|completed|finished)$");
    private static final Pattern NOT_DONE = Pattern.compile("^(?:not done|reopen|unmark)$");
    private static final Pattern PARTS = Pattern.compile("^parts?(?: used)? (.+)$");
    private static final Pattern SAVE = Pattern.compile("^save(?: it| the order| work order)?$");
    private static final Pattern SPLIT = Pattern.compile("\\s*(?:,|\\band\\b|\\bthen\\b|\\.)\\s*");

    private VoiceCommands() {
    }

    /** Words worth biasing the recognizer towards: the vocabulary the commands understand. */
    public static List<String> vocabulary() {
        List<String> words = new ArrayList<>(WorkOrderForm.CUSTOMERS);
        words.addAll(WorkOrderForm.PRIORITIES);
        words.addAll(List.of("priority", "customer", "book it for", "schedule", "mark done",
                "parts", "save", "tomorrow", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday"));
        return words;
    }

    /**
     * What the words mean depends on where the user is. In a text field they are dictation into
     * it; in the customer, priority or date field they pick the matching value; with nothing
     * focused they are {@link #apply(String, WorkOrderForm) commands}.
     */
    public static List<String> applyInContext(String spoken, WorkOrderForm form) {
        Component focused = form.getFocused();
        String text = spoken.strip();
        if (focused == form.getSite() || focused == form.getParts()) {
            ((com.vaadin.flow.component.textfield.TextField) focused).setValue(text);
            return List.of("into " + label(focused));
        }
        if (focused == form.getProblem()) {
            String before = form.getProblem().getValue();
            form.getProblem().setValue(before.isBlank() ? text : before + " " + text);
            return List.of("appended to " + label(focused));
        }
        if (focused == form.getCustomer()) {
            return List.of(applyOne("customer " + text.toLowerCase(Locale.ROOT), form));
        }
        if (focused == form.getPriority()) {
            return List.of(applyOne("priority " + text.toLowerCase(Locale.ROOT), form));
        }
        if (focused == form.getScheduled()) {
            return List.of(applyOne("book it for " + text.toLowerCase(Locale.ROOT), form));
        }
        if (focused == form.getCompleted()) {
            boolean yes = text.toLowerCase(Locale.ROOT).matches("^(yes|done|completed|finished|check|true)$");
            form.getCompleted().setValue(yes);
            return List.of(yes ? "Marked as completed" : "Marked as not completed");
        }
        return apply(spoken, form);
    }

    private static String label(Component field) {
        return field.getElement().getProperty("label", field.getClass().getSimpleName());
    }

    /** Applies what was said to the form. Returns one line per command saying what happened. */
    public static List<String> apply(String spoken, WorkOrderForm form) {
        List<String> outcomes = new ArrayList<>();
        for (String part : SPLIT.split(spoken.toLowerCase(Locale.ROOT).strip())) {
            if (!part.isBlank()) {
                outcomes.add(applyOne(part.strip(), form));
            }
        }
        return outcomes;
    }

    private static String applyOne(String command, WorkOrderForm form) {
        Matcher m;
        if ((m = PRIORITY.matcher(command)).matches()) {
            String value = capitalize(m.group(1));
            form.getPriority().setValue(value);
            return "Priority: " + value;
        }
        if ((m = CUSTOMER.matcher(command)).matches()) {
            String wanted = m.group(1);
            return WorkOrderForm.CUSTOMERS.stream()
                    .filter(c -> c.toLowerCase(Locale.ROOT).contains(wanted)
                            || wanted.contains(c.toLowerCase(Locale.ROOT).split(" ")[0]))
                    .findFirst()
                    .map(c -> {
                        form.getCustomer().setValue(c);
                        return "Customer: " + c;
                    })
                    .orElse("No customer called \"" + wanted + "\"");
        }
        if ((m = SCHEDULE.matcher(command)).matches()) {
            LocalDate date = parseDate(m.group(1));
            if (date == null) {
                return "Could not read a date from \"" + m.group(1) + "\"";
            }
            form.getScheduled().setValue(date);
            return "Scheduled for " + date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                    + " " + date;
        }
        if (DONE.matcher(command).matches()) {
            form.getCompleted().setValue(true);
            return "Marked as completed";
        }
        if (NOT_DONE.matcher(command).matches()) {
            form.getCompleted().setValue(false);
            return "Marked as not completed";
        }
        if ((m = PARTS.matcher(command)).matches()) {
            form.getParts().setValue(m.group(1));
            return "Parts used: " + m.group(1);
        }
        if (SAVE.matcher(command).matches()) {
            form.getSaveButton().click();
            return "Saved";
        }
        return "Didn't understand \"" + command + "\"";
    }

    private static LocalDate parseDate(String words) {
        LocalDate today = LocalDate.now();
        String w = words.replace("next ", "").strip();
        if (w.equals("today")) {
            return today;
        }
        if (w.equals("tomorrow")) {
            return today.plusDays(1);
        }
        for (DayOfWeek day : DayOfWeek.values()) {
            if (day.getDisplayName(TextStyle.FULL, Locale.ENGLISH).equalsIgnoreCase(w)) {
                return today.with(TemporalAdjusters.next(day));
            }
        }
        return null;
    }

    private static String capitalize(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
