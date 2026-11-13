package com.example.speechdemo.realtime;

import com.vaadin.draiv.session.AssistedUi;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.ClientCallable;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.icon.VaadinIcon;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * A live voice conversation with OpenAI's realtime model. A tap connects; then the user just
 * talks, the model answers by voice and operates the screen through the tools. Another tap,
 * Escape, or a quiet minute hangs up.
 *
 * <p>The audio goes between the browser and OpenAI directly (WebRTC). The server is involved
 * twice: it mints the session key, and it runs every tool call, on this UI and under its lock,
 * through {@code @ClientCallable} methods. The UI changes a tool makes travel back to the browser
 * in that same round trip, so no push is needed.
 */
public class RealtimeVoiceButton extends Button {

    public enum State { IDLE, CONNECTING, LISTENING, WORKING, SPEAKING, ERROR }

    private static final int IDLE_MS = 60_000;

    private static final String RUNTIME = """
            const mic = this, idleMs = $0;
            if (mic.__voice) { return; }
            const v = mic.__voice = { pc: null, dc: null, stream: null, audio: null, live: false,
                pending: [], seen: new Set(), idle: null };
            const report = (state, message) => mic.$server.voiceState(state, message || '');
            const send = (o) => { if (v.dc && v.dc.readyState === 'open') { v.dc.send(JSON.stringify(o)); } };
            const quiet = () => { clearTimeout(v.idle); v.idle = setTimeout(() => hangUp(), idleMs); };
            const close = () => {
              clearTimeout(v.idle);
              if (v.dc) { try { v.dc.close(); } catch (e) { } v.dc = null; }
              if (v.pc) { try { v.pc.close(); } catch (e) { } v.pc = null; }
              if (v.stream) { v.stream.getTracks().forEach(t => t.stop()); v.stream = null; }
              if (v.audio) { v.audio.srcObject = null; v.audio.remove(); v.audio = null; }
              v.live = false; v.pending = []; v.seen.clear();
              mic.removeAttribute('data-live');
            };
            const hangUp = () => { if (v.live) { close(); report('IDLE'); } };
            // One tool call: run it on the server, then hand the result back to the model.
            const runTool = (name, callId, args) => {
              if (!callId || v.seen.has(callId)) { return; }
              v.seen.add(callId);
              report('WORKING');
              v.pending.push(mic.$server.callTool(name, args || '{}')
                  .catch(e => JSON.stringify({ error: String(e && e.message || e) }))
                  .then(output => send({ type: 'conversation.item.create',
                      item: { type: 'function_call_output', call_id: callId, output } })));
            };
            const onEvent = async (ev) => {
              let p;
              try { p = JSON.parse(ev.data); } catch (e) { return; }
              switch (p.type) {
                case 'input_audio_buffer.speech_started': quiet(); report('LISTENING'); break;
                case 'conversation.item.input_audio_transcription.completed':
                  if (p.transcript && p.transcript.trim()) { mic.$server.heard(p.transcript.trim()); }
                  break;
                case 'response.output_item.done':
                  if (p.item && p.item.type === 'function_call') {
                    runTool(p.item.name, p.item.call_id, p.item.arguments);
                  }
                  break;
                case 'response.done': {
                  const calls = (p.response && p.response.output || []).some(o => o.type === 'function_call');
                  if (calls) {
                    const waiting = v.pending; v.pending = [];
                    await Promise.all(waiting);
                    send({ type: 'response.create' });   // let the model speak about what it did
                  } else if (p.response && p.response.status === 'failed') {
                    report('ERROR', (p.response.status_details && p.response.status_details.error
                        && p.response.status_details.error.message) || 'The voice model failed.');
                  }
                  break;
                }
                case 'output_audio_buffer.started': quiet(); report('SPEAKING'); break;
                case 'output_audio_buffer.stopped': quiet(); report('LISTENING'); break;
                case 'error': console.warn('[voice]', p.error); break;
              }
            };
            const connect = async () => {
              report('CONNECTING');
              v.live = true;
              try {
                const s = JSON.parse(await mic.$server.mintSession());
                if (s.error) { throw new Error(s.error); }
                const pc = v.pc = new RTCPeerConnection();
                const audio = v.audio = document.createElement('audio');
                audio.autoplay = true;
                document.body.appendChild(audio);
                pc.ontrack = (e) => { audio.srcObject = e.streams[0]; };
                const stream = v.stream = await navigator.mediaDevices.getUserMedia(
                    { audio: { echoCancellation: true, noiseSuppression: true, autoGainControl: true } });
                stream.getTracks().forEach(t => pc.addTrack(t, stream));
                const dc = v.dc = pc.createDataChannel('oai-events');
                dc.addEventListener('message', onEvent);
                dc.addEventListener('open', () => { report('LISTENING'); quiet(); });
                const offer = await pc.createOffer();
                await pc.setLocalDescription(offer);
                const r = await fetch(s.calls_url + '?model=' + encodeURIComponent(s.model), {
                  method: 'POST', body: offer.sdp,
                  headers: { Authorization: 'Bearer ' + s.client_secret, 'Content-Type': 'application/sdp' } });
                if (!r.ok) { throw new Error('OpenAI refused the call (' + r.status + ').'); }
                await pc.setRemoteDescription({ type: 'answer', sdp: await r.text() });
                if (!v.live) { close(); return; }
                mic.setAttribute('data-live', '');
              } catch (e) {
                close();
                report('ERROR', e && e.name === 'NotAllowedError'
                    ? 'The browser did not allow the microphone.' : String(e && e.message || e));
              }
            };
            mic.addEventListener('click', () => {
              if (mic.hasAttribute('disabled')) { return; }
              if (v.live) { hangUp(); } else { connect(); }
            });
            document.addEventListener('keydown', (e) => { if (e.key === 'Escape') { hangUp(); } });
            mic.__voiceHangUp = hangUp;
            """;

    private final RealtimeSessions sessions;
    private final String instructions;
    private final BiConsumer<State, String> onState;
    private final Consumer<String> onHeard;

    public RealtimeVoiceButton(RealtimeSessions sessions, String instructions,
            BiConsumer<State, String> onState, Consumer<String> onHeard) {
        super("Talk", VaadinIcon.MICROPHONE.create());
        this.sessions = sessions;
        this.instructions = instructions;
        this.onState = onState;
        this.onHeard = onHeard;
        addThemeVariants(ButtonVariant.PRIMARY);
        setTooltipText("Tap to start a voice conversation, tap again (or Escape) to end it");
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        getElement().executeJs(RUNTIME, IDLE_MS);
    }

    public void hangUp() {
        getElement().executeJs("if (this.__voiceHangUp) { this.__voiceHangUp(); }");
    }

    @ClientCallable
    private String mintSession() {
        return sessions.mint(instructions);
    }

    /** The tool runs here, on the user's own UI: nothing the browser sends names which UI. */
    @ClientCallable
    private String callTool(String name, String argsJson) {
        return AssistedUi.callWith(UI.getCurrent(), () -> sessions.invoke(name, argsJson));
    }

    @ClientCallable
    private void voiceState(String state, String message) {
        State parsed;
        try {
            parsed = State.valueOf(state);
        } catch (IllegalArgumentException e) {
            parsed = State.IDLE;
        }
        setText(parsed == State.IDLE || parsed == State.ERROR ? "Talk" : "Hang up");
        onState.accept(parsed, message);
    }

    @ClientCallable
    private void heard(String text) {
        onHeard.accept(text);
    }
}
