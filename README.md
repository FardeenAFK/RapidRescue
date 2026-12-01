# RapidRescue

**Ambulance dispatch that always sends help to the most urgent call first.**

RapidRescue is a desktop app for an emergency dispatch desk. Calls come in, the most severe one always rises to the top, the dispatcher sends it to a free ambulance, and every finished trip is saved for search and review. It runs on Windows and macOS.

![The guided demo](docs/media/demo-preview.gif)

## Watch it in 30 seconds

[**▶ RapidRescue in 30 seconds**](docs/media/RapidRescue-30s.mp4): the problem, the five steps (register, queue, dispatch, complete, review) and where to get it. A longer [1:48 explainer](docs/media/RapidRescue-Explainer.mp4) explains every button.

## Project documents

- [Final presentation (PowerPoint)](docs/RapidRescue_Final_Presentation.pptx): team and topic, motivation, objectives, class diagram, demo video, challenges
- [Report (PDF)](docs/RapidRescue_Technical_Report.pdf): introduction, objectives, team roles, class diagram, demo screenshots, conclusion
- [UML class diagram](docs/diagram/class-diagram.svg)

## Download

Go to **[Releases](../../releases/latest)** and pick your computer. Java is already inside these downloads, so there is nothing else to install.

| Computer | Download | Then |
|---|---|---|
| **Windows** | `RapidRescue-Windows.zip` | Unzip it, open the `RapidRescue` folder, double-click **RapidRescue.exe** |
| **Mac** | `RapidRescue-macOS.zip` | Unzip it, right-click **RapidRescue.app** › **Open** (first time only) |
| Any computer with Java 17+ | `RapidRescue.jar` | `java -jar RapidRescue.jar` |

> **Windows says "Windows protected your PC"?** Click **More info**, then **Run anyway**. The app isn't signed by Microsoft, which costs money; it's safe to run.

## Show the demo

The app can play a whole shift by itself: a cursor clicks each button, a spotlight shows what is happening, and a caption explains it in five chapters (take the call, prioritise, dispatch, complete, review).

- In the app: click **▶ Play demo** at the top right. Use **Pause**, **Next** or **Stop demo** at any time.
- Windows download: double-click **Play-Demo.bat**.
- Mac download: double-click **Play Demo.command**.
- From the jar: `java -jar RapidRescue.jar --demo`

When you're done, click **New session** to clear everything and start for real.

## How to use it

1. **Take the call.** Type the caller's name, phone and location, pick the emergency (▾ lists common ones), and choose a severity: **1 Critical**, **2 Serious**, **3 Moderate** or **4 Minor**.
2. **Register call.** The call joins the queue. The most severe call is always on top; equal calls keep their arrival order.
3. **Dispatch next call.** The top call goes to the first free ambulance. If all five are busy, the call waits safely and the button explains why.
4. **Complete trip** (Fleet tab). When a crew reports back, confirm the response time. It's pre-filled with the real time since the call. The free ambulance goes straight to the next waiting call.
5. **Review** (History and Statistics tabs). Sort trips fastest first, search any call by its ID, and see the shift's totals.

| Shortcut | Windows | Mac |
|---|---|---|
| New call | Ctrl+N | ⌘N |
| Dispatch next call | Ctrl+D | ⌘D |
| Find a call | Ctrl+F | ⌘F |

Other details: waiting times update by themselves, phone numbers that already have an open call are flagged as duplicates, and the app asks before closing while calls are still open (data is kept in memory only).

## Screenshots

| Queue | Fleet |
|---|---|
| ![Queue](docs/screenshots/queue.png) | ![Fleet](docs/screenshots/fleet.png) |
| **History, fastest first** | **Statistics** |
| ![History](docs/screenshots/sorted.png) | ![Statistics](docs/screenshots/stats.png) |

## How it works

RapidRescue was built for **BIC2214 Data Structures & Algorithms**. It uses three data structures and two algorithms, written by hand. No `ArrayList`, `LinkedList`, `PriorityQueue`, `TreeMap` or library sort is used for the program's data.

| Part | Used for | Cost |
|---|---|---|
| **Priority queue (min-heap)**, built by hand | Waiting calls; most severe first, then arrival order | insert / remove next O(log n), peek O(1) |
| **Singly linked list with tail**, built by hand | History of finished trips | append O(1), traverse O(n) |
| **Array** | The fleet of 5 ambulances | direct access O(1) |
| **Linear Search** | Find any call by its ID | O(n) |
| **Insertion Sort** | Trips by response time | O(n²) worst, O(n) best, stable |

```
src/rapidrescue/
  model/    EmergencyCall, Ambulance, CallStatus
  ds/       CallPriorityQueue (min-heap), TripHistoryList (linked list + tail)
  algo/     TripAlgorithms (Linear Search, Insertion Sort)
  service/  DispatchService (all the logic)
  gui/      RapidRescueApp (window + guided demo), Ui (Apple-style look)
  Main.java (window, --demo, or --console)
test/rapidrescue/RapidRescueTests.java       18 logic tests
test/rapidrescue/gui/GuiButtonTest.java      presses every button in the real window (45 checks)
```

The report is in [docs/RapidRescue_Technical_Report.pdf](docs/RapidRescue_Technical_Report.pdf) and the UML class diagram in [docs/diagram/class-diagram.svg](docs/diagram/class-diagram.svg).

## Build from source

Needs Java 17 or newer.

```bash
./build.sh                                    # Mac / Linux: compile, run 18 tests, make RapidRescue.jar
build.bat                                     # Windows: the same
java -jar RapidRescue.jar                     # open the app
java -jar RapidRescue.jar --demo              # open it and play the guided demo
java -jar RapidRescue.jar --console           # text menu
java -cp out rapidrescue.gui.GuiButtonTest    # press every button automatically (45 checks)
```

Every push of a version tag (`v*`) builds the Windows and Mac downloads on GitHub's own machines, with Java bundled by `jpackage`, and attaches them to a release. See [.github/workflows/release.yml](.github/workflows/release.yml).

The explainer video is made with code: [promo/](promo/) has the voice script, the recorder that films the app's own demo, and the HTML film that HyperFrames renders.

## Team

BIC2214 Data Structures & Algorithms, UCSI University (Bangladesh Branch Campus). Course lecturer: Prof. Dr. Syed Akhter Hossain.

| Member | ID | Data structure | Algorithm / logic | Interface |
|---|---|---|---|---|
| Km TARIFUL ISLAM SHOCCHO | 1702500411 | Min-heap priority queue | Severity ordering, registering, validation, dispatch | Call form, Statistics |
| MD Zahirul Islam | 1702600421 | Singly linked list (trip history) | Linear Search, completing trips, auto-dispatch | History and search |
| Md Fardeen Islam | 1702600414 | Array of ambulances (fleet) | Insertion Sort, statistics | Main window, Queue, Fleet, guided demo |

Each member also wrote the tests for their own part; integration, the report and the presentation were done together.

*RapidRescue is a student project for learning, not a certified medical or emergency system.*
