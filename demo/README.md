# speech-demo

One screen (a field-service work order), three ways to talk to it. Built for the blog post in
`../post.md`; its job is to be deployed once and screenshotted.

## Run

```bash
OPENAI_API_KEY=… mvn spring-boot:run        # http://localhost:8087/
```

The WebSpeech add-on (`org.parttio:web-speech:3.0.0`) comes from Maven Central and the draiv
libraries, not released yet, as snapshots from Vaadin's pre-release repository (declared in
`pom.xml`). To try a local draiv build instead, install it into `~/.m2` first:

```bash
(cd ../../ && ./mvnw -pl flow-automation-commons,flow-automation-components,flow-automation-ai,draiv,draiv-ai install -DskipTests)
```

Without `OPENAI_API_KEY` the app runs, and pages 1 and 2 work (dictation, read aloud, on-device
check). The goal bar on page 2 and page 3 need the key.

Browser support: speech recognition works in Chrome, Edge, Safari and Firefox 160+ (page 2 says
so when it doesn't). On-device recognition: Chrome/Edge 139+ and Firefox 160+ when the page asks for it; Safari
does it on its own whenever Apple's framework can for the device and language, and the page
cannot choose. The
add-on can record and let the server transcribe for a browser without the API; this demo leaves
that out to keep the code small.

Language: the demo is hard-wired to US English everywhere (the browser microphones, the
commands, the agent, the realtime model), whatever the browser or OS language is. Page 2's
Settings can switch the microphones' language; the commands and the agents stay English.

## Pages

| Route | What to try | Code |
|---|---|---|
| `/os` | Focus a field, start the OS dictation (macOS 🎤 key, Windows Win+H), talk. Turn on Voice Control / Voice Access and say "Click Save work order". | `OsDictationView` — no speech code. |
| `/web-speech` | The page lists four things to try, in order: hold the mic in *Site address* (or F8 in any field) and say an address; with nothing focused hold F8 / *Hold to command* and say "priority urgent and customer Borealis, book it for Friday"; press *Read aloud*; say a whole job into the agent's field (tap the mic to listen until the next tap, or hold it while talking) and press Enter or Fill in whenever you like (needs the key, otherwise disabled with the reason). *Settings* opens the language, voice and engine knobs plus the on-device check. | `WebSpeechView` (+ `TryList`, `SpokenGoalBar`), `VoiceCommandBar` + `VoiceCommands`, `SpeechSettingsDialog` |
| `/realtime` | *Talk*, then describe a job. Leave something out and the model asks. "Save it" presses the button. | `RealtimeView`, `realtime/RealtimeVoiceButton` (WebRTC + tool relay), `realtime/RealtimeSessions` (session minting, draiv tools) |

## When a browser listens but nothing happens

Page 2 wraps the browser's `SpeechRecognition` (`SpeechEventLog`) and logs every event of every
session, with timestamps, to the browser console (`[speech] …`) and to the server log under
`speech.browser`: start with the options in effect, the audio/speech phases, each result with
its text, errors with their code, end, and the start/stop/abort calls. Errors and empty sessions
also show as notifications. Reload the page after opening the console; the wrapper has to be in
place before the add-on loads.

Safari notes from the field: recognition needs Siri or Dictation enabled in System Settings, and it stays silent for a language tag without a region
(`en`); the add-on now adds one.

## Screenshots wanted for the post

1. `/web-speech` while dictating, the text appearing in the description, the status "Hearing you…".
2. `/web-speech` with the Settings dialog open, engine "on this device only", and the availability notification.
3. `/realtime` mid-conversation: the form half filled, the transcript lines, "Listening".
4. macOS Voice Control's "Show numbers" overlay on `/os` (taken outside the browser's control).

## Where the time goes

- `RealtimeVoiceButton` is ~120 lines of JavaScript in a Java text block: WebRTC setup, the
  event loop, and the tool relay. There is deliberately no frontend build; the same approach the
  add-on uses.
- Tool calls run inside a `@ClientCallable`, so they happen on the user's own UI, under its lock,
  and the UI changes return in the same round trip. `AssistedUi.callWith(ui, …)` binds the UI
  for draiv's tools the way the in-app text agent does.
