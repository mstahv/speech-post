# speech-demo

One screen (a field-service work order), three ways to talk to it: the operating system's
dictation, the Web Speech API through the WebSpeech add-on, and a gpt-realtime conversation that
drives the screen through draiv. Built for the blog post in `../post.md`.

## Run

```bash
OPENAI_API_KEY=… mvn spring-boot:run        # http://localhost:8087/
```

Every dependency comes from a Maven repository: the WebSpeech add-on from Maven Central and
draiv's experimental snapshots from Vaadin's pre-release repository, both declared in `pom.xml`.
Without `OPENAI_API_KEY` the app runs and pages 1 and 2 work; the goal bar on page 2 and page 3
are disabled, with the reason shown.

The demo is hard-wired to US English everywhere (the browser microphones, the commands, the
agents), whatever the browser or OS language is. Page 2's Settings can switch the microphones'
language; the commands and the agents stay English.

Speech recognition works in Chrome, Edge, Safari and Firefox 160+. On-device recognition:
Chrome/Edge 139+ and Firefox 160+ when the page asks for it (Settings on page 2); Safari does it
on its own whenever Apple's framework can for the device and language.

## Pages

| Route | What to try | Code |
|---|---|---|
| `/os` | Focus a field, start the OS dictation (macOS 🎤 key, Windows Win+H), talk. Turn on Voice Control / Voice Access and say "Click Save work order". | `OsDictationView`, no speech code. |
| `/web-speech` | The page lists four things to try, in order: hold the mic in *Site address* (or F8 in any field) and say an address; with nothing focused hold F8 / *Hold to command* and say "priority urgent and customer Borealis, book it for Friday"; press *Read aloud*; say a whole job into the agent's field (tap the mic to listen until the next tap, or hold it while talking) and press Enter or Fill in whenever you like. *Settings* opens the language, voice and engine knobs plus the on-device check. | `WebSpeechView` (+ `TryList`, `SpokenGoalBar`), `VoiceCommandBar` + `VoiceCommands`, `SpeechSettingsDialog` |
| `/realtime` | *Talk*, then describe a job. Leave something out and the model asks. "Save it" presses the button. | `RealtimeView`, `realtime/RealtimeVoiceButton` (WebRTC + tool relay), `realtime/RealtimeSessions` (session minting, draiv tools) |

Fields the agents change get draiv's lasting change mark (a tint and a ✦ after the label) until
you edit them yourself.

## When a browser listens but nothing happens

Page 2 wraps the browser's `SpeechRecognition` (`SpeechEventLog`) and logs every event of every
session to the browser console (`[speech] …`) and to the server log under `speech.browser`:
start with the options in effect, the audio/speech phases, each result with its text, errors
with their code, end, and the start/stop/abort calls. Errors and empty sessions also show as
notifications. Reload the page after opening the console; the wrapper has to be in place before
the add-on loads.

Safari needs Siri or Dictation enabled in System Settings.
