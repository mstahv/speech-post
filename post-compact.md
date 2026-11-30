# Talking to your Vaadin app: three ways to add speech, and which one wins

<!-- Compact cut of post.md, 2026-11-13. Author: Matti Tahvonen. Target: vaadin.com/blog. Same
     structure, screenshots and diagrams; about a quarter less prose. Code is from web-speech-demo/. Lines
     marked "verify" carry a claim to check before publishing. -->

For a long time, talking to software was something you did on a phone, in a car, or because you
had to. Dictation was for people who couldn't type, voice control for people who couldn't use a
mouse, and the rest of us tolerated the occasional "Hey Siri" misfire.

That is changing from two directions at once. The louder one is the language-model side: once an
application has an agent that understands *"book the Borealis job for Friday and mark it urgent"*,
typing that sentence starts to feel like the slow way. Speech is simply the fastest way to get a
sentence out of a human, roughly 150 words a minute against 40 for a good typist, and sentences
are now something applications can act on.

The quieter one is the browser. The Web Speech API has existed since 2013 with one browser
conspicuously missing, and this month Firefox 160 shipped it, with recognition on the device from
day one. <!-- verify: Firefox 160.0, 2026-11-10 --> For the first time every major browser can turn
speech into text, and increasingly without sending the audio anywhere.

I think two things follow for the business applications most Vaadin developers build:

1. **Voice input will spread beyond accessibility.** Not as a replacement for the GUI, but as a
   second way in: people will talk where a sentence beats five clicks, or where their hands and
   eyes are elsewhere. A technician under a machine, a nurse between patients.
2. **The winning pattern is mixed.** The screen stays the source of truth. You say what you want,
   you *see* what happened, and you fix it with the mouse if the model got it wrong. A voice
   assistant that hides the GUI behind a chat transcript throws away the best feedback channel we
   have.

This post is about the plumbing: how to get speech into and out of a Vaadin application today,
what each option costs, and where I think it is heading. There are three ways, and they are less
competitors than layers. I built a small demo that does all three to the same screen, a
field-service work order; the screenshots and code come from it.

![The demo's work order being filled in by voice: the realtime model has set the customer, the address, the description and the priority, and is answering.](screenshots/realtime-conversation.png)
*The same work order, filled in by talking to it. I'll get to how.*

## 1. Let the operating system do it

The first option costs nothing, and most developers forget it exists. Every operating system has
dictation built in, and voice control on top of it: on macOS the microphone key dictates into the
focused field and *Voice Control* clicks by name ("Click Save work order", "Show numbers"); on
Windows 11 it is `Win + H` and *Voice Access*; iOS and Android have the same pair.

None of this needs a line of code in your application. It needs something cheaper and rarer:
**semantics**. Voice control clicks a button by its visible label, so "Save work order" works and
an icon-only button doesn't. Dictation goes into the focused field, so the tab order matters. It
works in practice to exactly the degree that your accessibility is in order: voice control is a
screen reader that clicks. Vaadin's components get the basics right, with proper labels,
accessible names and keyboard handling, and
[vaadin.com/accessibility](https://vaadin.com/accessibility) covers the rest. An app that passes
that bar is already voice-controllable, and, as it happens, a lot easier for an AI agent to
operate.

![The work order form with no speech code at all: labelled fields and a button that says what it does, which is all the operating system's voice control needs.](screenshots/os-dictation.png)
*No speech code. Labels are the whole integration.* <!-- replace with a macOS Voice Control
"Show numbers" capture over this form, taken on a Mac -->

What the operating system can't do is *understand*. It types the words and clicks the names; it
doesn't know that "the Borealis job" means the Customer field or that "Friday" is a date. And it
is per-user setup: you can't put a microphone into your UI and have it work for everyone. For
dictation into a notes field that is still the right answer. Recommend the system feature, make
sure your labels are good, and move on.

## 2. Let the browser do it: the Web Speech API

The next layer is the [Web Speech API](https://developer.mozilla.org/en-US/docs/Web/API/Web_Speech_API):
`SpeechRecognition` for speech to text, `SpeechSynthesis` for text to speech, and both now
reachable from Java in a Vaadin app. This blog has been here before: Sami Ekblad wrote about
[adding speech recognition to Vaadin apps](https://vaadin.com/blog/adding-speech-recognition-to-vaadin-apps)
and [always-listening wake words](https://vaadin.com/blog/always-listening-voice-commands-for-vaadin-web-applications)
in 2023, and Manolo Carrasco's *Voice Engine* add-on has wrapped the API for years. Those posts
hold up; what has changed is where the recognition runs, and what you can do with the text.

### Where the audio goes

This is the question to ask about every speech feature, and the browser's answer is changing:

- By default Chrome sends your audio to Google and Edge to Microsoft. Fine for a demo, a problem
  for a hospital.
- Since Chrome 139 (and Edge) a page can *ask* for **on-device recognition** with
  `processLocally = true`, check for a language pack with `available()` and download it with
  `install()`. Without the hint Chrome keeps using Google even on a machine that could do it
  locally; with it, the first request downloads the pack and recognition stays on the device from
  then on, offline included. <!-- verify: observed 2026-11-13 with the demo; Chrome 139 as the
  first stable with processLocally -->
- Safari is the quiet exception: WebKit keeps the audio on the device whenever the device and
  language support it, and uses Apple's servers only otherwise. The page gets no say (no
  `processLocally`, no pack to install), and the system prompt still mentions sending speech data
  to Apple, because that is its generic wording for every app. <!-- source: WebKit
  WebSpeechRecognizerTask.mm sets requiresOnDeviceRecognition when supported, since 2020-12 -->
- Firefox 160 arrived this month with all of the above, on the device. <!-- verify: BCD says 160;
  Firefox for Android still none -->

Speech synthesis is simpler: it works everywhere, with whatever voices the OS has.

### From Java

The [WebSpeech add-on](https://github.com/parttio/web-speech) (the 3.0 rewrite of Voice Engine,
by the Parttio collective) gives this a typed Java API plus ready-made components. The common
case is one line:

```java
TextArea problem = new TextArea("Problem description");
add(problem, new DictationButton(problem), new ReadAloudButton(problem));
```

The button starts listening in the click itself, no server round trip, and writes the words into
the field *while the user speaks*; only the final text reaches the server. Where the audio goes
is one option, and the one I expect every serious application to set:

```java
RecognitionOptions.builder()
        .engine(RecognitionEngine.PREFER_ON_DEVICE)
        .lang(Locale.of("fi", "FI"))
        .phrases(List.of("Borealis Dairy", "Cityline Properties"))  // bias, applied on the device
        .build();
```

`PREFER_ON_DEVICE` uses the device when the language pack is there, downloads it for next time
when it isn't, and uses the vendor's cloud meanwhile. `ON_DEVICE_ONLY` never sends audio
anywhere. And if the audio must stay out of the vendor's cloud but the feature has to work
everywhere, `ON_DEVICE_OR_SERVER` records instead and hands the audio to a transcriber you plug in
(Spring AI, Azure, a local Whisper).

### What that buys you over the operating system

Dictation into a text field is where the two overlap, and where the OS is hard to beat. The
browser API pays off the moment speech is *part of the application*:

- **It works for every user, with nothing to set up.** The microphone is in your UI, in every
  browser.
- **The application decides the policy, per field.** Which language (the customer's, not the
  UI's), whether the audio may leave the device, push-to-talk or toggle. A free-text field in
  Finnish and a product-code field that must stay on-site can have two different sessions.
- **The recognizer knows your vocabulary.** `phrases(...)` biases recognition towards the words
  on the screen: customer names, product codes. Chrome applies it to on-device recognition only
  (142+), one more reason to prefer the device. <!-- verify: Chrome 142 per BCD -->
- **Context decides what the words mean.** The server knows which field has focus. In the demo,
  holding `F8` in the address field dictates the address; in the Priority field *"urgent"* picks
  the option; in the date field *"Friday"* becomes a date; with nothing focused, the words are a
  command.
- **Speech doesn't have to land in a field at all.** The transcript is a string in a listener on
  the server, and what happens next is ordinary application code. In the demo a microphone with
  no field (hold it, or hold `F8` anywhere) takes *"priority urgent and customer Borealis and book
  it for Friday"*, and a dozen regular expressions set three fields. No language model, and the
  GUI shows what it understood.
- **It talks back.** `SpeechSynthesis` reads an order, a validation error or an agent's answer
  aloud with the voices the OS already has.

```java
SpeechRecognition recognition = SpeechRecognition.create(this, RecognitionOptions.builder()
        .lang(Locale.ENGLISH)
        .phrases(VoiceCommands.vocabulary())   // customer names, priorities, the verbs
        .build());
recognition.bindTrigger(holdButton, TriggerMode.HOLD);   // starts in the browser, no round trip
recognition.bindKey(Key.F8, TriggerMode.HOLD);           // or while F8 is held, anywhere on the page
recognition.addEndListener(spoken -> outcome.setText(
        String.join(", ", VoiceCommands.apply(spoken, form))));   // "priority urgent" → Priority: Urgent
```

![After "priority urgent and customer Borealis and book it for Friday": a notification lists Priority: Urgent, Customer: Borealis Dairy, Scheduled for Friday, and the form shows the three values.](screenshots/web-speech-command.png)
*Speech as a command: no field, no model, a listener and some regular expressions.*

None of this is exotic, which is the point: the same event-and-listener programming as a button
click, with a microphone where the button was.

![Dictating into the problem description: the words appear in the field while the user speaks, the microphone in the field is lit, and a status says Hearing you.](screenshots/web-speech-dictating.png)
*`DictationButton` mid-sentence. The words land in the field as they come; the server sees only the final text.*

### Text is where it gets interesting

Everything so far produces text, and until recently that was the end of the story: the 2023 posts
matched it against a list of commands, which works for a handful of verbs and falls apart on the
sentence a human actually says.

What changed is that the text can now go to a language model that *operates the UI*. In the demo
the same `DictationButton` sits in the prompt field of a goal bar from
[draiv](https://vaadin.com/blog/driving-vaadin-apps-with-macros-automation-and-ai), Vaadin's
experiment in letting agents drive Vaadin apps through their server-side component tree. When the
user stops talking, the sentence runs as a goal: the agent inspects the form, fills in what it
can, and leaves the rest alone.

```java
class SpokenGoalBar extends AiGoalBar {
    SpokenGoalBar(UiAssistant assistant) {
        super(assistant, "Fill in",
              "Fill in the work order on screen from this description: \"%s\". "
            + "Set only the fields it gives a value for; do not save.");
        setChangeIndication(IndicationStyle.STICKY);   // mark what the agent changed until the user edits it
        DictationButton mic = new DictationButton(getPromptField());   // tap to listen, or hold to talk
        getPromptField().setSuffixComponent(mic);
        mic.getRecognition().finishBefore(button());   // a click mid-dictation finishes it first
        mic.getRecognition().addEndListener(text -> button().click());
    }
}
```

"Borealis Dairy, cooling unit tripping, urgent, book it for next Friday" fills the customer, the
description, the priority and the date in about ten seconds, and leaves Save alone. One thing
worth copying: when the text came from the microphone, the goal says so and asks the agent to
match names approximately. A recognizer hears "Borealis" as "Boreal is" now and then; a language
model shrugs that off if told to.

![After the spoken request: customer Borealis Dairy, description, priority Urgent and next Friday's date are filled in; the request is still visible in the goal bar's prompt field.](screenshots/web-speech-agent.png)
*The spoken sentence, visible in the prompt, and what the agent did with it: every field it changed carries draiv's tint and a ✦ after the label, until the user edits it. Save was left for the user.*

The marks on the four fields are draiv's: every component the agent writes to is tinted, with a
✦ after its label, until the user next changes it by hand. A glance at the form tells you what
the machine touched.

This is the mixed mode in its simplest form. Nothing about it is voice-specific on the agent side:
the spoken sentence is a typed one, visible, logged, editable before it runs or after. The
microphone is an input method, and that is its strength. It is also its limit: the agent can't
ask back. "Which Friday?" has to become a notification, and the answer a new request.

## 3. Talk *with* it: realtime conversation

The third layer gives up text in the middle. OpenAI's `gpt-realtime` is a speech-to-speech model:
audio in, audio out, tool calls in between, over WebRTC from the browser. The model listens,
decides, calls your tools and answers in a voice, and you can interrupt it mid-sentence. If you
watched Marc Englund's [Vaadin Create 2026 session on Draiv](https://vaadin.com/vaadin-create-2026),
this is what he was using for most of the demo: the application operated almost entirely by
talking to it, the screen showing the result. <!-- verify: video id AzZ-5LTBwD4 -->

The model on its own is a voice with no hands. What makes it useful is the piece in between:
draiv connects the conversation to the live Vaadin UI the user is looking at. The model gets the
same small set of tools the text agent has, to see the screen and set a field or press a button,
on the user's own session, so what it does shows up as it does it. It never guesses at HTML or
coordinates; it works with the components you wrote. The server opens the session, the API key
stays there, and the audio goes between the browser and OpenAI directly. The first screenshot in
this post is this page, the marked fields set by the model's tool calls.

And it feels different. You say "Cityline, lobby doors won't lock, today", the fields fill while
the model says "Done, priority?", you say "high", and it is. For a hands-busy user the
back-and-forth is the whole point. It also costs more, in every sense:

- **Money.** Audio tokens are priced far above text: roughly $0.15–0.20 a minute, and the session
  is open the whole time, not just while someone talks. <!-- verify against the OpenAI pricing
  page at publish time -->
- **Privacy.** The audio goes to OpenAI, full stop. No on-device option, no choice of provider.
- **Auditability.** The model acts on the audio; the transcript you can show is a side channel.
- **The room.** Spoken answers are great with a headset and intrusive in an open office.

## The same three, as architecture

What moves where is most of the difference.

<!-- Mermaid sources also in diagrams.md; rendered PNGs in screenshots/arch-*.png if the blog
     platform does not render Mermaid. -->

**1. The operating system does it.** The application never learns that speech was involved; it
sees a value change and a click.

```mermaid
flowchart LR
    user((User)) -- speech --> os
    subgraph device [User's device]
        os[OS dictation /<br/>voice control] -- types, clicks --> browser[Browser<br/>focused field, buttons]
    end
    browser -- value changed,<br/>button clicked --> app[Vaadin app<br/>server]
```

**2. The browser does it.** Audio becomes text inside the browser, and only text reaches your
server. The dotted paths are the policy the application sets.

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

**3. A realtime conversation.** The audio goes between the browser and OpenAI directly. Your
server mints a short-lived key and runs every tool call on the user's own UI.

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

## Side by side

| | OS dictation & voice control | Web Speech API | Realtime conversation |
|---|---|---|---|
| Code in your app | None (good labels) | A component or a few lines of Java | A draiv component, and the tools it already has |
| Where the audio goes | The device (mostly) | The device, when asked (Chrome, Edge, Firefox) or when it can (Safari); else the vendor's cloud, or your own transcriber | OpenAI |
| Works offline | Yes | On-device mode only | No |
| Browsers | All | Chrome, Edge, Safari, Firefox 160+ | Any with WebRTC |
| Understands intent | No | Only with an agent behind it | Yes, natively |
| Can ask back | No | No (one request at a time) | Yes |
| Speaks back | Screen reader only | Yes, with the OS voices | Yes, with the model's voice |
| What the user can check | The typed text | The text before or after it runs | A transcript, after the fact |
| Cost per use | Nothing | Nothing (or a transcription call) | Tens of cents a minute |
| Lock-in | None | A W3C API | One vendor's protocol |

## Where I think this goes

My bet, for the applications Vaadin is used for, is on the middle row, and on the on-device
column of it.

The realtime models are the most impressive thing in this post, and to be fair to them: if the
token price doesn't matter and nothing stops the audio from going to a remote service, this is a
remarkably smooth way to operate an application already today. I tried the demo in Finnish for
the fun of it, a language of some five and a half million speakers in a world of eight billion,
and it just worked. But most of what a business application needs from voice is
not conversation, and for many of them one of those constraints does bind. It is a sentence, understood, acted on, and shown. Recognition on the device is
already fast enough for that, costs nothing per request, and leaves the audio where privacy
officers want it. Put a capable text agent behind it and you get nearly everything the realtime
model gives you, with text in the middle that you can log, show, edit and test. The one thing you
lose, the model asking back, is worth a lot less in a UI that already shows what happened and lets
you fix it with a click. The browsers are moving the same way: on-device recognition in Chrome,
now in Firefox, and offline recognition and contextual biasing in the specification work.
<!-- verify: WebAudio/web-speech-api PRs 157/159 -->

Language is the honest exception, and I say this as a Finn speaking English to these things. A
browser recognizer hears my accent and hands on a guess; a language model behind it is correcting
a transcript it never heard. The realtime model hears the audio itself, gets the sentence right
far more often, and asks when it didn't. It is also broad: OpenAI lists 57 languages in which
gpt-realtime meets its quality bar, Finnish included, against the handful the browsers recognize
on the device today. <!-- source: Azure Voice Live language support page, 2026-09; see notes.md -->
The browsers' lists grow with every release, though, and the policy is per field, so offer the
languages your users actually speak, on the device where the pack exists, and let the rest fall
back.

So, for a new Vaadin application in 2026:

1. **Make it accessible.** Labels on everything. The operating system's voice control is then
   yours for free, and so is much of what an agent needs to operate the UI.
2. **Add dictation where sentences are typed.** A `DictationButton` on the long text fields,
   `PREFER_ON_DEVICE`, or `ON_DEVICE_ONLY` where the audio must not leave the building. An
   afternoon's work.
3. **Put an agent behind the sentence** where the sentence is a request, not content. That is
   where draiv is heading.
4. **Reach for realtime** for the hands-busy, eyes-busy, headset-wearing cases, and wherever the
   per-minute price and the audio leaving the building are not objections; then it is the
   smoothest thing you can ship today.

## Try it

The demo application behind the screenshots is at <!-- link once deployed -->, with the source
<!-- link -->. It needs an OpenAI key for the two agent parts; dictation and read-aloud work
without one. The WebSpeech add-on 3.0 is in the Directory <!-- verify at publish: link -->.
draiv is not public yet; the demo pulls its experimental snapshot jars from Vaadin's pre-release
repository, so the source runs as is. If the agent parts caught your interest, the
[earlier draiv post](https://vaadin.com/blog/driving-vaadin-apps-with-macros-automation-and-ai)
has a form to sign up as an early adopter. If you are building something voice-shaped on Vaadin,
I would like to hear what you are running into.
