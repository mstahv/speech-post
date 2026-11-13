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

Nothing open from the demo against the `voice-engine-3.0` branch at `d1ab8e8` (2026-11-13):
everything the demo found (server-only engines, `Recording`, `setContinuous`, end-listener docs,
the Spring AI and E2E recipes, the Firefox wording, `bindKey`, guarded pointer capture, append to
the value the user sees, phrases only on the device) has landed, and the demo uses it.

Open after `d1ab8e8`:

- **A bare language tag is silent in Safari.** `RecognitionOptions.lang(Locale.ENGLISH)` becomes
  `lang="en"`; Safari then listens (the chime plays) but never delivers a result or an error.
  `en-US` works. Worth a javadoc warning on `lang(...)`, or normalising a language-only locale to
  a default region in the add-on, or at least an error when `end` comes without results in
  Safari with a region-less tag.

- **Acting on a live target mid-session.** With `setLiveTarget(field)` the words are in the
  browser, and the server gets the value only at `end`. Any server-side action that reads the
  field while the session is active sees the old value: in the demo, Fill in (or Enter) during
  dictation made the goal bar say "Type what you want first" although the text was visibly
  there. The demo now intercepts Enter in the field and clicks on the submit button in the
  browser, stops the session first, and runs the action from the end listener. That is the
  shape of a generic add-on feature: `recognition.finishBefore(submitButton)` (and Enter in the
  live target by default): stop, wait for `end` to set the value on the server, then replay the
  click or key event so the application's own handler runs with the value in place. Every
  search box with a microphone needs it. Until then, draiv's own voice-input bar (PR #86)
  should do the same inside `AiGoalBar`.

- **Tap-or-hold on a toggle trigger** (memo-2 item 4) came up again: the goal bar's microphone
  should start on the press, stay on after a short tap, and stop on release after a longer press.
  The demo does it with ~25 lines of JS over the add-on's TOGGLE binding (start on pointerdown,
  swallow the trailing click, stop on pointerup when held over 400 ms). `TriggerMode.TAP_OR_HOLD`
  in `bindTrigger` would make that the default for a field's microphone.

The memo-2 items the demo did not touch (which engine actually ran, a
`TRANSCRIBING` phase, transcription failure messages, duration limits) remain as listed in
`voice-engine-3-memo-2.md`.

### draiv (PR #86 dictation, PR #87 realtime)

Landed from the demo: #118 (goal bar button centred on its field), #119 (launchers implement
`HasEnabled`). The demo needs a draiv-ai built from main after those.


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
