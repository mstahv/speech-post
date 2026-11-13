# Notes, sources and findings

## Sources used in the post

- Issue #85 in draiv-experiment: dictation (A, PR #86, branch `proto/voice-dictation`) vs
  realtime conversation (B, PR #87, branch `proto/voice-realtime`); comparison tables there.
- `voice-engine-3-memo.md` and `voice-engine-3-memo-2.md` in the draiv repo root: what draiv
  needed from the add-on; most of it landed in the 3.0 draft.
- WebSpeech add-on 3.0: branch `voice-engine-3.0` of parttio/addon-voice-engine, at commit
  `014840d` (2026-11-13; renamed to `org.parttio:web-speech` in 2295733). Package
  `org.vaadin.webspeech`. Not released; built locally as 3.0.0-SNAPSHOT.
- Pre-release post: https://vaadin.com/blog/driving-vaadin-apps-with-macros-automation-and-ai
  (Marc Englund, 2026-09-30). Mentions "realtime voice" and that Parempi was driven by voice.
- Vaadin Create 2026: https://vaadin.com/vaadin-create-2026. Marc's session "Introducing Draiv:
  Your GUI as an A(gent)I(nterface)", YouTube id `AzZ-5LTBwD4`. Recordings need a free account.
- Older posts: https://vaadin.com/blog/adding-speech-recognition-to-vaadin-apps (Sami Ekblad,
  2023-05-15, "Voice Recognition" add-on from the Directory) and
  https://vaadin.com/blog/always-listening-voice-commands-for-vaadin-web-applications (Sami,
  2023-05-08, Picovoice Porcupine wake words).
- On-device Web Speech in Chrome: available from Chrome 139 per the chrome-ai-dev-preview-discuss
  group; MDN documents `available()`, `install()`, `processLocally` and the
  `on-device-speech-recognition` Permissions-Policy. No official release note found.
- Safari: `webkitSpeechRecognition` since 14.1 / iOS 14.5; addpipe's SpeechAnalyzer article
  (2026-08-17) found it still goes to Apple's servers on macOS 26 and fails offline.
- Firefox: **shipped in Firefox 160 (160.0 released 2026-11-10)** with `processLocally`,
  `available()` and `install()` from the start; `phrases` accepted but without effect; Firefox
  for Android still none (bugzil.la/1244242). Source: MDN browser-compat-data
  `api/SpeechRecognition.json` on main, 2026-11-13; release date from whattrainisitnow.com.
  Chrome: unprefixed `SpeechRecognition` + on-device 139, `phrases` 142. Safari: prefixed since
  14.1, no on-device members. caniuse.com was still showing Firefox as unsupported.
- Realtime pricing (third-party summaries, verify on openai.com): gpt-realtime-2.1 audio $32 in /
  $64 out per 1M tokens; mini $10 / $20; roughly $0.15–0.20 per balanced minute; WebRTC session
  creation bills 15 s. Older `gpt-realtime` is what the demo uses by default.
- Typing vs speaking speed: ~40 wpm typing vs ~150 wpm speech is the commonly quoted figure;
  find a citable source or soften.

## Screenshots in the post

All taken in headless Chromium against the running demo, 2x, Aura "Sunset Glass":

- `os-dictation.png`: the page as is. Replace with a real macOS Voice Control capture.
- `web-speech-dictating.png`: a scripted fake `SpeechRecognition` dictating; the add-on's live
  target and phase listener are real.
- `web-speech-agent.png`: the fake speech delivered the request, and draiv's text agent (gpt-5)
  really filled the form.
- `realtime-conversation.png`: **partly staged.** The form was filled through the real tool relay
  (`callTool('inspect')` then `callTool('apply_many')` on the button's `$server`), but the
  conversation state ("Hang up", "Answering…") and the "You:" transcript line were injected with
  `voiceState`/`heard`, since headless Chromium has no microphone. Retake with a real conversation
  before publishing.

## Open questions for the post

- Who signs it? (Matti, Marc, or both.)
- Deployment target for the demo and whether the OpenAI parts are enabled publicly (cost!). Option:
  deploy with a key but a small realtime idle timeout, or gate page 3 behind a shared passcode.
- Do we want a short video/GIF of the realtime page instead of a screenshot?

## Findings while building the demo (for the add-on 3.0.0 and the draiv PRs)

<!-- filled in as they come up -->

### WebSpeech add-on

All five findings from the first demo build landed in add-on commit `014840d` ("Server-only
engines, Recording parameter object, single-request dictation", 2026-11-13), and the demo and the
post now use them:

- `RecognitionEngine.ON_DEVICE_OR_SERVER` and `SERVER` (was: not expressible; the post's advice
  needed `PREFER_ON_DEVICE` + fallback, which still allowed the vendor cloud).
- `SpeechToText.transcribe(Recording)` with `fileName()`, `lang()`, `phrases()` (was: every
  Spring AI user wrote the same `ByteArrayResource` + `getFilename()` trick).
- `DictationButton.setContinuous(false)` for one request (was: the goal never ran in the first
  demo build because the default is continuous).
- `addEndListener` javadoc says the live target already has its final value.
- README: the Spring AI fallback snippet and the fake-`SpeechRecognition` E2E recipe.

Found after `014840d`, while adding the voice command bar:

- A HOLD trigger's `pointerdown` handler calls `setPointerCapture` unguarded. A synthetic
  `PointerEvent` (a keyboard shortcut forwarded as a pointer press, or a test) throws "No active
  pointer with the given id" and the session never starts. A try/catch around it is cheap.
- There is no way to bind a key as a trigger. The demo forwards F8 as a Space keydown/keyup on
  the button, which the binding understands; `bindKey(Key.F8, TriggerMode.HOLD)` on
  `SpeechRecognition` (global, not only when the button has focus) would make push-to-talk from
  the keyboard a one-liner.

- The README and javadoc say "Firefox has no speech recognition". Since Firefox 160
  (2026-11-10) it has, on-device included, so the "Browser support" section and the server-fallback
  motivation ("Firefox has no SpeechRecognition") want rewording before 3.0.0: the fallback is for
  Firefox for Android, locked-down Chromium builds, and the "never the vendor's cloud" policy.

- Latent, same family as a demo bug: with a live target and `append = true`, the server's base
  for the final `setValue` is the server-side value at `begin()` (`liveBase`), while the browser
  joins onto the field's actual `original`. If the user edited the field and the session starts
  without a blur (a keyboard trigger, or a trigger that doesn't take focus, e.g. in Safari where
  buttons don't focus on click), the server's value is stale and the final value differs from
  what the user saw during dictation. The browser could send `original` with the `start` event
  and the server use that as the base. (The demo hit the same thing in its own append logic and
  fixed it with `ValueChangeMode.LAZY`.)

Still open after `014840d`: the four above. The memo-2 items the demo did not touch
(tap-or-hold trigger, which engine actually ran, a `TRANSCRIBING` phase, transcription failure
messages, duration limits) remain as listed in `voice-engine-3-memo-2.md`.

### draiv (PR #86 dictation, PR #87 realtime)

- `AiGoalBar` is a `Composite` without `HasEnabled`, so an application cannot disable it (e.g.
  while the key is missing) without subclassing for `getContent().setEnabled(false)`. The demo
  does that; `AiGoalBar implements HasEnabled` would be the fix.
- `AiGoalBar` aligned its button to the END of the row, so under Aura (fields 44 px, buttons
  36 px) the button hung below the field's top edge. Fixed in PR #118 (merged 2026-11-13: centre, since the
  prompt has no label; `BASELINE` was tried and lands the button at the field's top edge). The
  demo needs a draiv-ai built from main after that merge.

- Verified in the demo against the real OpenAI API (issue #85 noted neither prototype had been):
  the hand-wired dictation → `AiGoalBar` path fills the work order in ~10 s with gpt-5 at minimal
  reasoning (inspect, two `list_capabilities`, one `apply_many`), and a realtime session mints
  with the chat tool catalogue as functions. The WebRTC call itself needs a real microphone and
  was not exercised headless.

- The demo's `SpokenGoalBar` runs the goal with `button().click()` from the add-on's end listener.
  A public `run()` on `AbstractAssistLauncher` would make "run when the user stops talking"
  one line in applications, independent of which microphone is used.
- The realtime path in the demo (`RealtimeSessions` + `RealtimeVoiceButton`) is a trimmed copy of
  PR #87's `RealtimeVoice` + `RealtimeVoiceButton`, minus the scope handling. If #87 lands, the
  demo should use the library class instead.
