package com.example.speechdemo;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.ClientCallable;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.notification.Notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.vaadin.webspeech.RecognitionErrorCode;
import org.vaadin.webspeech.SpeechRecognition;

/**
 * Diagnostics for a browser that listens but says nothing back. Wraps the browser's
 * {@code SpeechRecognition} constructor so that every event of every session (start, the audio
 * and speech phases, each result with its text, errors with their code, end, and the calls to
 * start/stop/abort) is written to the browser console and sent to the server log
 * ({@code speech.browser}) with a timestamp. Add it to the page before the first microphone.
 *
 * <p>{@link #report(String, SpeechRecognition)} adds the server side: a notification for every
 * error the add-on reports, and for a session that ended without any text.
 */
@Tag("div")
public class SpeechEventLog extends Component {

    private static final Logger log = LoggerFactory.getLogger("speech.browser");

    private static final String WRAP = """
            const host = this;
            const Impl = window.SpeechRecognition || window.webkitSpeechRecognition;
            if (!Impl || Impl.__speechEventLog) { return; }
            const send = (line) => { console.log('[speech] ' + line); host.$server.event(line); };
            send('browser: ' + navigator.userAgent + ' | ' + (window.SpeechRecognition ? 'SpeechRecognition' : 'webkitSpeechRecognition')
                + ' | processLocally supported: ' + ('processLocally' in Impl.prototype)
                + ' | SpeechRecognitionPhrase: ' + (typeof SpeechRecognitionPhrase !== 'undefined'));
            let n = 0;
            const Wrapped = function () {
              const r = new Impl();
              const id = 's' + (++n), t0 = Date.now();
              const at = () => id + ' +' + (Date.now() - t0) + 'ms ';
              ['start', 'audiostart', 'soundstart', 'speechstart', 'speechend', 'soundend', 'audioend',
               'result', 'nomatch', 'error', 'end'].forEach((type) => r.addEventListener(type, (e) => {
                let extra = '';
                if (type === 'start') {
                  extra = ' lang=' + r.lang + ' continuous=' + r.continuous + ' interim=' + r.interimResults
                      + ' local=' + r.processLocally + ' phrases=' + (r.phrases ? r.phrases.length : 'n/a');
                } else if (type === 'result') {
                  const parts = [];
                  for (let i = 0; i < e.results.length; i++) {
                    const res = e.results[i];
                    parts.push((res.isFinal ? 'final' : 'interim') + '#' + i + '="' + (res[0] ? res[0].transcript : '') + '"');
                  }
                  extra = ' resultIndex=' + e.resultIndex + ' ' + parts.join(' ');
                } else if (type === 'error') {
                  extra = ' ' + e.error + (e.message ? ' (' + e.message + ')' : '');
                }
                send(at() + type + extra);
              }));
              const start = r.start.bind(r), stop = r.stop.bind(r), abort = r.abort.bind(r);
              r.start = () => { send(at() + 'start() called'); return start(); };
              r.stop = () => { send(at() + 'stop() called'); return stop(); };
              r.abort = () => { send(at() + 'abort() called'); return abort(); };
              return r;
            };
            Wrapped.prototype = Impl.prototype;
            Wrapped.__speechEventLog = true;
            ['available', 'install'].forEach((k) => { if (typeof Impl[k] === 'function') { Wrapped[k] = Impl[k].bind(Impl); } });
            window.SpeechRecognition = Wrapped;
            window.webkitSpeechRecognition = Wrapped;
            """;

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        getElement().executeJs(WRAP);
    }

    @ClientCallable
    private void event(String line) {
        log.info(line);
    }

    /** Tells the user about every error and about a session that heard nothing. */
    public static void report(String name, SpeechRecognition recognition) {
        recognition.addErrorListener(error -> {
            log.warn("{}: error {} ({}) {}", name, error.code(), error.jsCode(), error.message());
            if (error.code() != RecognitionErrorCode.ABORTED) {
                Notification.show(name + ": " + describe(error.code()) + " [" + error.jsCode()
                        + (error.message() == null || error.message().isBlank() ? "" : ": " + error.message()) + "]",
                        6000, Notification.Position.BOTTOM_START);
            }
        });
        recognition.addEndListener(transcript -> {
            log.info("{}: ended, transcript=\"{}\"", name, transcript);
            if (transcript == null || transcript.isBlank()) {
                Notification.show(name + ": listening ended without any text. See the browser console "
                        + "or the server log (speech.browser) for the events.", 6000,
                        Notification.Position.BOTTOM_START);
            }
        });
    }

    private static String describe(RecognitionErrorCode code) {
        return switch (code) {
            case NO_SPEECH -> "no speech was detected";
            case NOT_ALLOWED, SERVICE_NOT_ALLOWED -> "the browser did not allow speech recognition";
            case NETWORK -> "the recognition service could not be reached";
            case LANGUAGE_NOT_SUPPORTED -> "the language is not supported";
            case ON_DEVICE_UNAVAILABLE -> "on-device recognition is not available";
            case AUDIO_CAPTURE -> "no microphone";
            case RECOGNITION_UNAVAILABLE -> "this browser has no speech recognition";
            default -> "speech recognition failed";
        };
    }
}
