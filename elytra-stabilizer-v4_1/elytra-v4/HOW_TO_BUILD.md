# How to Build — Step by Step (Windows)

## Requirements
- Java 21 installed (you already have it — Feather uses it)
- Internet connection (to download Gradle and Fabric toolchain)

---

## Step 1 — Get the Gradle Wrapper JAR

The one file that can't be included is `gradle/wrapper/gradle-wrapper.jar` (it's a binary).
Download it from here and put it in the `gradle/wrapper/` folder:

**Download link:**
https://github.com/FabricMC/fabric-example-mod/raw/refs/heads/1.21.4/gradle/wrapper/gradle-wrapper.jar

Save it to: `elytra-stabilizer\gradle\wrapper\gradle-wrapper.jar`

---

## Step 2 — Open a Command Prompt in the project folder

1. Extract the zip somewhere, e.g. `C:\Users\nick-\Desktop\elytra-stabilizer\`
2. Open that folder in File Explorer
3. Click the address bar, type `cmd`, press Enter

---

## Step 3 — Build

```bat
gradlew.bat build
```

The first run downloads Gradle (~150MB) and the Fabric toolchain (~500MB).
This takes a few minutes. Subsequent builds are fast.

---

## Step 4 — Get your JAR

The built mod will be at:
```
build\libs\elytra-stabilizer-3.0.0.jar
```

Copy it to:
```
C:\Users\nick-\AppData\Roaming\.minecraft\mods\
```

That's the same folder Feather loads mods from (you can see it in the launch args in your log).

---

## Troubleshooting

**"JAVA_HOME is not set"**
Find where Java 21 is installed. From the log it's Eclipse Adoptium.
Run this in cmd:
```bat
where java
```
Then set it:
```bat
set JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-21.0.3.9-hotspot
gradlew.bat build
```

**Build fails with yarn mappings error**
The yarn mappings for 1.21.10 may not be published yet under that exact build number.
Edit `gradle.properties` and change:
```
yarn_mappings=1.21.10+build.1
```
to the latest available — check: https://fabricmc.net/develop/

**Mixin errors at runtime**
Make sure you're using the jar from `build\libs\elytra-stabilizer-3.0.0.jar`
and NOT from `build\libs\elytra-stabilizer-3.0.0-sources.jar` (that one won't work).
