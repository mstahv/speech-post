# Speech post — working directory

A blog post for the Vaadin blog about speech recognition and synthesis in Vaadin
applications, plus a small demo application to take screenshots from. This directory
is its own git repository and is excluded from the draiv repository
(`.git/info/exclude`), so nothing here lands in `vaadin/draiv-experiment`.

| Path | What |
|---|---|
| `post.md` | The post. English, for vaadin.com/blog. Sections marked `<!-- verify -->` have claims to check before publishing. |
| `post-compact.md` | A shorter cut of the same post, about a quarter less prose, same screenshots and diagrams. |
| `demo/` | A Spring Boot + Vaadin 25 app with one screen (a field-service work order) and three ways to talk to it: the operating system's dictation, the Web Speech API through the WebSpeech add-on, and a gpt-realtime conversation that drives the screen through draiv. See `demo/README.md`. |
| `screenshots/` | Captures for the post (empty until taken). |
| `notes.md` | Sources, numbers and open questions gathered while writing. |

## Prerequisites for the demo

- The WebSpeech add-on 3.0.0 (`org.parttio:web-speech`) comes from Maven Central.
- The draiv libraries are pre-release snapshots from Vaadin's pre-release repository
  (`https://maven.vaadin.com/vaadin-prereleases`, declared in `demo/pom.xml`). To run the demo
  against a local draiv build instead, install the libraries first:
  `./mvnw -pl flow-automation-commons,flow-automation-components,flow-automation-ai,draiv,draiv-ai install -DskipTests`
  in the draiv repository.
- `OPENAI_API_KEY` for the AI parts (the text agent behind the goal bar, the server-side
  transcription fallback for Firefox, and the realtime conversation). Without it the app
  runs, and the dictation and read-aloud parts work; the AI parts are hidden or disabled.
