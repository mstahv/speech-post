# Architecture diagrams

Mermaid sources for the post. Rendered copies are in `screenshots/arch-*.png` (made with the
`render-diagrams.cjs` script), for a blog platform that doesn't render Mermaid.

## 1. The operating system does it

```mermaid
flowchart LR
    user((User)) -- speech --> os
    subgraph device [User's device]
        os[OS dictation /<br/>voice control] -- types, clicks --> browser[Browser<br/>focused field, buttons]
    end
    browser -- value changed,<br/>button clicked --> app[Vaadin app<br/>server]
```

The application never knows speech was involved. It needs labels and a sane tab order, nothing else.

## 2. The browser does it: the Web Speech API

```mermaid
flowchart LR
    user((User)) -- speech --> rec[Browser<br/>SpeechRecognition]
    rec <-. audio / text .-> local[On-device engine<br/>never leaves the device]
    rec <-. audio / text .-> cloud[(Browser vendor's<br/>speech service<br/>optional: the app's choice)]
    rec -- text, live --> field[A field<br/>in the browser]
    rec -- final text --> app[Vaadin app on your server<br/>a listener gets the text]
    app -- a value, a command,<br/>or a goal for an agent --> field
    app -- text to read aloud --> synth[Browser SpeechSynthesis<br/>reads aloud to the user]
    classDef opt stroke-dasharray: 4 3, color:#777, stroke:#999;
    class cloud opt
```

Where the dotted audio path goes is the application's choice: `PREFER_ON_DEVICE`, `ON_DEVICE_ONLY`, or the
browser's default. The server only ever sees text.

## 3. Talk with it: a realtime conversation

```mermaid
flowchart LR
    user((User)) <-- speech<br/>both ways --> browser
    subgraph device [User's device]
        browser[Browser<br/>WebRTC peer]
    end
    subgraph openai [OpenAI]
        model[(gpt-realtime)]
    end
    subgraph server [Your server]
        app[Vaadin app<br/>runs each tool on the user's UI]
    end
    browser <-- audio in and out,<br/>events on a data channel --> model
    browser -- ① mint a session --> app
    app -- short-lived key --> browser
    model -- ② function call --> browser
    browser -- ③ callTool --> app
    app -- ④ result, UI changes --> browser
    browser -- ⑤ function result --> model
```

The audio never touches your server. The server mints the key once and runs each tool call on the user's
own UI, under its lock; the UI changes return in that same round trip.
