# 2. Technology Stack

## 2.1 Core Language & Runtime

| Item | Value |
|---|---|
| Language | Java 17 |
| Java Release Flag | `--release 17` (maven-compiler-plugin) |
| Module System | JPMS (`module-info.java`) — named module `com.exam` |
| Build Tool | Apache Maven (wrapper: `mvnw.cmd`) |
| Maven Plugin | `javafx-maven-plugin 0.0.8` |

---

## 2.2 JavaFX Version

| Item | Value |
|---|---|
| JavaFX Version | **21.0.2** |
| Modules used | `javafx-controls`, `javafx-fxml`, `javafx-swing` |
| UI markup | FXML (9 screen files) |
| Styling | CSS (single `style.css`) |
| SwingFXUtils | Used in `WebcamService` to convert `BufferedImage` → JavaFX `Image` |

---

## 2.3 Maven Dependencies (`pom.xml`)

| Dependency | GroupId | ArtifactId | Version | Purpose |
|---|---|---|---|---|
| JavaFX Controls | `org.openjfx` | `javafx-controls` | 21.0.2 | UI widgets (TableView, Button, etc.) |
| JavaFX FXML | `org.openjfx` | `javafx-fxml` | 21.0.2 | FXML loader, `@FXML` injection |
| JavaFX Swing | `org.openjfx` | `javafx-swing` | 21.0.2 | `SwingFXUtils.toFXImage()` for webcam |
| MySQL Connector | `com.mysql` | `mysql-connector-j` | 9.1.0 | JDBC driver for MySQL |
| jBCrypt | `org.mindrot` | `jbcrypt` | 0.4 | BCrypt password hashing |
| Webcam Capture | `com.github.sarxos` | `webcam-capture` | 0.3.12 | Webcam proctoring access |

---

## 2.4 Database

| Item | Value |
|---|---|
| DBMS | MySQL (any 8.x compatible) |
| Database name | `online_exam_db` |
| Character set | `utf8mb4` / `utf8_general_ci` |
| JDBC URL | `jdbc:mysql://127.0.0.1:3306/online_exam_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true` |
| Connection config | `src/main/resources/database.properties` |
| Schema init | `src/main/resources/database.sql` |
| Phase 3 migration | `src/main/resources/migrate_phase3.sql` |

---

## 2.5 Standard Libraries Used (No Extra Dependency)

| Library | Source | Usage |
|---|---|---|
| `java.net.http.HttpClient` | JDK 11+ built-in | HTTP/1.1 POST requests to AI APIs |
| `java.security` / BCrypt | via `jbcrypt` | Password hashing |
| `java.nio.file` | JDK built-in | File copy, path manipulation in `FileHandler` |
| `java.util.concurrent` | JDK built-in | Volatile fields, thread management in `WebcamService` |
| `javafx.concurrent.Task` | JavaFX | Background DB tasks without blocking UI thread |
| `javax.imageio.ImageIO` | JDK built-in | Saving webcam frames as JPEG |
| `java.awt.Desktop` | JDK built-in | Opening reference files with OS default application |

---

## 2.6 AI Libraries & Configuration

| Item | Value |
|---|---|
| AI integration | Custom HTTP client — **no third-party AI SDK** |
| Supported providers | OpenAI, OpenRouter, Ollama (local) |
| Protocol | OpenAI-compatible `/v1/chat/completions` endpoint |
| Config file | `src/main/resources/ai.properties` |
| JSON parsing | Manual string parsing (no `gson` / `jackson`) |
| HTTP version | Forced HTTP/1.1 to avoid ALPN handshake failures with Cloudflare |
| Request timeout | 60 seconds per AI call |
| History window | Last 10 messages (prevents token overflow) |

**ai.properties keys:**

```properties
provider=openai          # openai | openrouter | ollama
api.key=sk-...
model=gpt-4o-mini
base.url=https://api.openai.com/v1    # optional, default shown
ollama.url=http://localhost:11434     # for Ollama only
ollama.model=llama3                   # for Ollama only
```

---

## 2.7 Webcam Libraries

| Item | Value |
|---|---|
| Library | `webcam-capture 0.3.12` by Sarxos |
| GroupId | `com.github.sarxos` |
| Resolution | 320×240 pixels |
| Frame rate | ~10 fps (100 ms polling interval) |
| Frame format | JPEG (saved via `ImageIO.write`) |
| Integration | `javafx.swing` bridge — `SwingFXUtils.toFXImage()` |
| Storage path | `uploads/webcam_recordings/{examTitle}_{timestamp}/frame_NNNNN.jpg` |
| Module fix | `--add-opens java.base/java.lang=ALL-UNNAMED` (BridJ reflective access) |

---

## 2.8 Build Configuration Notes

```xml
<!-- Forces HTTP/1.1 to prevent ALPN negotiation failure with Cloudflare CDN -->
<jvmArgs>
    <jvmArg>-Djdk.httpclient.allowRestrictedHeaders=host</jvmArg>
    <jvmArg>-Djdk.internal.httpclient.disableHostnameVerification</jvmArg>
    <jvmArg>--add-opens=java.base/java.lang=ALL-UNNAMED</jvmArg>  <!-- BridJ / webcam-capture -->
    <jvmArg>--enable-native-access=javafx.graphics</jvmArg>
</jvmArgs>
```
