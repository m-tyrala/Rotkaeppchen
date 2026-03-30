# Troubleshooting

## Build fails: `jlink executable does not exist`

**Symptom:**
```
Execution failed for task ':app:compileDebugJavaWithJavac'.
> jlink executable C:\Users\tyral\.vscode\extensions\redhat.java-...\jre\...\bin\jlink.exe does not exist.
```

**Cause:** Gradle picked up VS Code's embedded Red Hat Java extension JRE instead of the system JDK. That JRE is not a full JDK and lacks `jlink`.

**Fix:** `gradle.properties` must explicitly point to JDK 17:
```properties
org.gradle.java.home=C\:\\Program Files\\Eclipse Adoptium\\jdk-17.0.18.8-hotspot
```

---

## `Unresolved reference 'DefaultPlayerUiController'`

**Symptom:**
```
Unresolved reference 'ui'
Unresolved reference 'DefaultPlayerUiController'
```

**Cause:** `DefaultPlayerUiController` was moved to a separate `custom-ui` artifact in v12+ of `android-youtube-player`. The README examples don't always show the import, which implies it's in `core` — it isn't. The correct package is `core.customui`, not `core.ui`.

**Fix:** Add the `custom-ui` dependency alongside `core`:
```kotlin
// app/build.gradle.kts
implementation("com.pierfrancescosoffritti.androidyoutubeplayer:custom-ui:13.0.0")
```

Correct import:
```kotlin
import com.pierfrancescosoffritti.androidyoutubeplayer.core.customui.DefaultPlayerUiController
```

