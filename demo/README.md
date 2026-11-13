# speech-demo

One screen (a field-service work order), three ways to talk to it. Built for the blog post in
`../post.md`; its job is to be deployed once and screenshotted.

## Run

```bash
# once: the WebSpeech add-on 3.0 (unreleased) and the draiv libraries into ~/.m2
git clone -b voice-engine-3.0 https://github.com/parttio/addon-voice-engine.git && (cd addon-voice-engine && mvn install -DskipTests)
(cd ../../ && ./mvnw -pl flow-automation-commons,flow-automation-components,flow-automation-ai,draiv,draiv-ai install -DskipTests)

OPENAI_API_KEY=… mvn spring-boot:run        # http://localhost:8087/
```

Without `OPENAI_API_KEY` the app runs, and pages 1 and 2 work (dictation, read aloud, on-device
check). The goal bar on page 2 and page 3 need the key.

Browser support: speech recognition works in Chrome, Edge, Safari and Firefox 160+ (page 2 says
so when it doesn't). On-device recognition: Chrome/Edge 139+ and Firefox 160+, not Safari. The
add-on can record and let the server transcribe for a browser without the API; this demo leaves
that out to keep the code small.

## Pages

| Route | What to try | Code |
|---|---|---|
| `/os` | Focus a field, start the OS dictation (macOS 🎤 key, Windows Win+H), talk. Turn on Voice Control / Voice Access and say "Click Save work order". | `OsDictationView` — no speech code. |
| `/web-speech` | *Dictate* into the description; hold the mic in the address field; *Read aloud*; switch the engine to "on this device only" and press "Can this device do it offline?". Hold *Hold to command* (or F8 anywhere) and say "priority urgent and customer Borealis and book it for Friday": no field, the transcript goes to `VoiceCommands` on the server. Context: hold F8 while in a field and the words go into that field (Customer, Priority and the date pick the matching value); the button itself is always a command. With the key: say a work order into the goal bar and watch the agent fill the form; without it the bar is disabled and says why. | `WebSpeechView`, `DictationButton`, `ReadAloudButton`, `VoiceCommandBar` + `VoiceCommands`, `SpokenGoalBar` |
| `/realtime` | *Talk*, then describe a job. Leave something out and the model asks. "Save it" presses the button. | `RealtimeView`, `realtime/RealtimeVoiceButton` (WebRTC + tool relay), `realtime/RealtimeSessions` (session minting, draiv tools) |

## Screenshots wanted for the post

1. `/web-speech` while dictating, the text appearing in the description, the status "Hearing you…".
2. `/web-speech` with the engine set to "on this device only" and the availability notification.
3. `/realtime` mid-conversation: the form half filled, the transcript lines, "Listening".
4. macOS Voice Control's "Show numbers" overlay on `/os` (taken outside the browser's control).

## Where the time goes

- `RealtimeVoiceButton` is ~120 lines of JavaScript in a Java text block: WebRTC setup, the
  event loop, and the tool relay. There is deliberately no frontend build; the same approach the
  add-on uses.
- Tool calls run inside a `@ClientCallable`, so they happen on the user's own UI, under its lock,
  and the UI changes return in the same round trip. `AssistedUi.callWith(ui, …)` binds the UI
  for draiv's tools the way the in-app text agent does.
