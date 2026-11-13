# Notes, sources and findings

## Sources used in the post

- Issue #85 in draiv-experiment: dictation (A, PR #86, branch `proto/voice-dictation`) vs
  realtime conversation (B, PR #87, branch `proto/voice-realtime`); comparison tables there.
- `voice-engine-3-memo.md` and `voice-engine-3-memo-2.md` in the draiv repo root: what draiv
  needed from the add-on; most of it landed in the 3.0 draft.
- WebSpeech add-on 3.0: branch `voice-engine-3.0` of parttio/addon-voice-engine, commit
  2295733 ("Rename to WebSpeech for Vaadin (org.parttio:web-speech)"). Package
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
- Firefox: behind a flag, on-device implementation in progress (Mozilla dev-platform "Intent to
  prototype and ship Web Speech: SpeechRecognition (on device)"; Nov 2025 Google/Mozilla deck).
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

- `RecognitionEngine` has exactly ANY / PREFER_ON_DEVICE / ON_DEVICE_ONLY, so "on the device, else
  my server, never the vendor's cloud" is still not expressible (memo 2, gap 3). The post's
  advice "on-device preferred, server fallback for Firefox" is `PREFER_ON_DEVICE` + fallback,
  which still allows the vendor cloud in between. Worth fixing before 3.0.0 or documenting.
- `SpeechToText` is `(InputStream, contentType)`: OpenAI needs a file name with an extension, so
  every Spring AI user writes the same `ByteArrayResource` with `getFilename()` override (memo 2,
  gap 7). The demo does it in `WebSpeechView.transcribe`. A `Recording` parameter object, or at
  least a documented snippet in the README, would help.

- `new DictationButton(field)` is continuous by default: it listens until tapped again. For
  "say one request" (a goal bar, a search box) you want `continuous(false)`, so a pause ends the
  session and the request runs. First version of the demo had the default and the goal never ran
  in the headless test. Worth a sentence in the README, or a `DictationButton.oneSentence(field)`
  factory / `setContinuous(boolean)` on the button.
- The `end` listener runs *after* the live target's final value is set on the server (checked:
  `SpeechRecognition` sets the value, then fires end listeners), so `getPromptField().getValue()`
  is usable there. Not documented; the javadoc of `addEndListener` could say so.
- Headless Chromium with a fake `SpeechRecognition` works out of the box for E2E tests, as long
  as the fake fires `end` (non-continuous) or the test taps the button again (continuous).

### draiv (PR #86 dictation, PR #87 realtime)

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
