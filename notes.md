# Notes, sources and findings

## Sources used in the post

- Issue #85 in draiv-experiment: dictation (A, PR #86, branch `proto/voice-dictation`) vs
  realtime conversation (B, PR #87, branch `proto/voice-realtime`); comparison tables there.
- `voice-engine-3-memo.md` and `voice-engine-3-memo-2.md` in the draiv repo root: what draiv
  needed from the add-on; most of it landed in the 3.0 draft.
- WebSpeech add-on 3.0.0: https://github.com/parttio/web-speech (renamed from
  addon-voice-engine; tag `v3.0.0`, released 2026-11-13 to Maven Central as
  `org.parttio:web-speech`). Package `org.vaadin.webspeech`. The demo uses the release.
- draiv snapshots for the demo: Vaadin's pre-release repository
  (https://maven.vaadin.com/vaadin-prereleases, `0.0.1-alpha1-SNAPSHOT`). Published by the
  manual `snapshot.yml` workflow; republished from main on 2026-11-13 (build
  `20261113.134845-8`, includes #118 and #119). The demo compiles against it with no local
  draiv install.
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
- Safari: `webkitSpeechRecognition` since 14.1 / iOS 14.5. **Where the audio goes (researched
  2026-11-13):** WebKit's `Source/WebCore/Modules/speech/cocoa/WebSpeechRecognizerTask.mm`
  creates an `SFSpeechRecognizer` for the requested locale and does
  `if ([_recognizer supportsOnDeviceRecognition]) [_request setRequiresOnDeviceRecognition:YES];`
  (there since the first implementation, commit a883d05 2020-12-14, unchanged on main). Apple:
  `requiresOnDeviceRecognition` "determines whether a request must keep its audio data on the
  device". So Safari recognizes on the device wherever Apple's framework can for that device and
  language, and on Apple's servers otherwise; the page cannot choose (no `processLocally`,
  `available()`, `install()`). Availability check is `[recognizer isAvailable]`
  (MediaPermissionUtilities.mm), and Siri or Dictation must be enabled (WebKit bug 225298).
  WebKit's own prompt: "Allow “%@” to capture your audio and use it for speech recognition?";
  the "sent to Apple" wording is the OS-level Speech Recognition privacy prompt shown to every
  app using the framework, on-device or not. Apple's Siri & Dictation privacy page says audio
  "may be sent to Apple" for apps using Speech Recognition, and is stored only with the "Improve
  Siri and Dictation" opt-in. Third parties conflict: addpipe deep dive (2025-04) "Safari can
  transcribe English speech without being connected to the internet"; addpipe SpeechAnalyzer
  article (2026-08-17) "does not work offline" on macOS 26, hardware unstated; textintoaudio
  "on-device or on Apple's servers depending on language and device". Not tested locally; the
  post states the source-code behaviour as fact (Matti, 2026-11-13).
- Firefox: **shipped in Firefox 160 (160.0 released 2026-11-10)** with `processLocally`,
  `available()` and `install()` from the start; `phrases` accepted but without effect; Firefox
  for Android still none (bugzil.la/1244242). Source: MDN browser-compat-data
  `api/SpeechRecognition.json` on main, 2026-11-13; release date from whattrainisitnow.com.
  Chrome: unprefixed `SpeechRecognition` + on-device 139, `phrases` 142. Safari: prefixed since
  14.1, no on-device members. caniuse.com was still showing Firefox as unsupported.
- gpt-realtime languages: OpenAI's own docs publish no list. Microsoft's Voice Live API language
  support page (learn.microsoft.com, 2026-09-24) lists 57 languages for gpt-realtime /
  gpt-realtime-mini, "trained on 98 languages, OpenAI only lists the languages that exceeded
  <50% word error rate"; Finnish, Swedish, Norwegian, Danish, Icelandic, Estonian included.
  gpt-realtime-translate is separate: 70+ input languages, 13 output languages, no Finnish.
  Tried in the demo 2026-11-13 (instructions "Speak Finnish", transcription hint fi): worked
  well, form filled and questions asked back in Finnish, with the form's English option labels.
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
  really filled the form. The tint and ✦ on the four fields are draiv's `ChangeIndication`,
  STICKY style (the demo sets it on the goal bar; the default FLASH fades in a second).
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

Nothing open from the demo against the 3.0.0 release (2026-11-13).
Everything the demo found has landed and the demo uses it: server-only engines, `Recording`,
`setContinuous`, end-listener docs, the Spring AI and E2E recipes, the Firefox wording,
`bindKey`, guarded pointer capture, append to the value the user sees, phrases only on the
device, a region for bare languages (Safari), `TriggerMode.TAP_OR_HOLD` as the dictation
button's default, and `finishBefore(button)` plus Enter finishing a single-line live target.

The memo-2 items the demo did not touch (which engine actually ran, a `TRANSCRIBING` phase,
transcription failure messages, duration limits) remain as listed in `voice-engine-3-memo-2.md`.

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
