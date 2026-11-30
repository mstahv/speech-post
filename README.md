# Speech post — working directory

A blog post for the Vaadin blog about speech recognition and synthesis in Vaadin
applications, plus a small demo application to take screenshots from. This directory
is its own git repository and is excluded from the draiv repository
(`.git/info/exclude`), so nothing here lands in `vaadin/draiv-experiment`.

| Path | What |
|---|---|
| `post.md` | The post. English, for vaadin.com/blog. Sections marked `<!-- verify -->` have claims to check before publishing. |
| `post-compact.md` | A shorter cut of the same post, about a quarter less prose, same screenshots and diagrams. |
| `web-speech-demo/` | The demo application, its own git repository (github.com/mstahv/web-speech-demo, ignored here): a Spring Boot + Vaadin 25 app with one screen (a field-service work order) and three ways to talk to it: the operating system's dictation, the Web Speech API through the WebSpeech add-on, and a gpt-realtime conversation that drives the screen through draiv. See its README. |
| `vanalytics/` | Server-side usage analytics add-on, its own git repository (ignored here); the deployed demo uses it on its `vanalytics` branch. |
| `screenshots/` | Captures for the post (empty until taken). |
| `notes.md` | Sources, numbers and open questions gathered while writing. |

## Running the demo

Dependencies come from Maven repositories (the add-on from Central, draiv's snapshots from
Vaadin's pre-release repository), so `mvn spring-boot:run` in `web-speech-demo/` is all it takes. A local
draiv build can be used instead by installing it into `~/.m2` first (see the draiv repository).

`OPENAI_API_KEY` is needed for the AI parts (the text agent behind the goal bar and the realtime
conversation). Without it the app runs, and the dictation and read-aloud parts work; the AI parts
are disabled, with the reason shown.
