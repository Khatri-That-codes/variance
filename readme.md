# Variance Tracker

Variance is a local-first desktop app for recording positive and negative daily financial variances across branches and item types. It provides daily entry, historical review, monthly totals, interactive charts, and Excel/PNG exports.

## Features

- Record daily amounts by branch and item type using exact decimal values.
- Browse entries by branch and month, and reopen a selected day for editing.
- Add, rename, remove, and activate branches and item types.
- View monthly item trends or compare all items, with currency axes and date/value tooltips.
- Export the current graph or individual item graphs as PNG files. Single-item filenames include the item and month, for example `variance-Milk-2026-12.png`.
- Export a selected month and branches to an Excel workbook with one worksheet per branch, daily and monthly totals, formulas, and embedded line charts.
- Store application data locally in `~/.variance-app/variance-data.json`; no server or account is required.

## Technology stack

| Area | Technology |
| --- | --- |
| Language/runtime | Java 21 |
| Build | Apache Maven |
| Desktop UI and graphs | JavaFX (`javafx-controls`, `javafx-swing`) |
| Excel workbooks | Apache POI (`poi-ooxml`, XDDF charts) |
| Local JSON storage | Jackson (`jackson-databind`, `jackson-datatype-jsr310`) |
| Tests | JUnit 5 |
| Portable Windows packaging | JDK `jpackage` |

## Build and run

From the repository root, use a JDK 21 installation:

```powershell
.\mvnw.cmd -f .\variance-app\pom.xml -q package
java -jar .\variance-app\target\variance-app-1.0-SNAPSHOT.jar
```

The shaded JAR is `variance-app\target\variance-app-1.0-SNAPSHOT.jar`. A JAR still requires Java 21 on the computer where it runs.

## Create a portable Windows app

To run the app on another Windows x64 computer without installing Java, use a full JDK 21 that includes `jpackage` on the build computer. (Some IDE-bundled Java runtimes do not include `jpackage`.) In PowerShell, set `JAVA_HOME` to that JDK and run:

```powershell
$env:JAVA_HOME = "C:\path\to\jdk-21"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"

.\mvnw.cmd -f .\variance-app\pom.xml -q package

$inputDir = ".\dist\jpackage-input"
New-Item -ItemType Directory -Force $inputDir | Out-Null
Copy-Item .\variance-app\target\variance-app-1.0-SNAPSHOT.jar $inputDir

jpackage --type app-image --name Variance `
  --input $inputDir `
  --main-jar variance-app-1.0-SNAPSHOT.jar `
  --main-class com.variance.Launcher `
  --dest .\dist\app-image

Compress-Archive -Path .\dist\app-image\Variance `
  -DestinationPath .\Variance-Windows-x64.zip
```

Share `Variance-Windows-x64.zip`. The recipient extracts it and runs `Variance\Variance.exe`; the app image includes its own runtime. Build a separate package for each target operating system.


### Made with love by Jena <33
