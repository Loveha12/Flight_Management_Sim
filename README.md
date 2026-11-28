# Air Traffic Simulator (2025 Flight Management Simulation)

_This ReadMe is A.I generated_

A concurrent, multi-threaded flight management simulation with a JavaFX GUI, built in Java for the SAED (Software Architecture and Extensible Design) Assignment 1.

The simulation models **10 airports** placed at random positions on a 10×10 grid, each starting with **10 planes** (100 planes in total). Every airport receives a random stream of flight requests. When a request arrives, the airport dispatches a plane to the requested destination. On landing, the plane is serviced at the destination airport and then becomes available there for future flights.

## Features

- Animated map showing airports (`A0`–`A9`) and planes (`P<airportId><index>`, e.g. `P305`) in flight
- Live status bar: **Active Flights**, **In Service**, and **Completed Trips**
- Scrolling event log (operational, departed, landed, simulation start/end)
- **Start** / **End** buttons to control the simulation
- Graceful shutdown of all threads and thread pools

## Requirements

| Requirement          | Version                                                               |
| -------------------- | --------------------------------------------------------------------- |
| JDK (not just a JRE) | **17 or newer**                                                       |
| Gradle               | Not required to install; the included Gradle wrapper (8.14.3) is used |
| Internet connection  | Needed on the first build only, to download Gradle, JavaFX and PMD    |

You do **not** need to install JavaFX manually. The `org.openjfx.javafxplugin` Gradle plugin downloads JavaFX 19.0.2.1 (`javafx.controls`) automatically.

Check your Java version with:

```bash
java -version
```

If it reports a version lower than 17, install a newer JDK (for example [Eclipse Temurin](https://adoptium.net/)) and make sure `JAVA_HOME` points to it.

## Installation

1. Unzip the project and open a terminal in the project root (the folder containing `build.gradle`):

   ```bash
   unzip 2025_Flight_Management_Simulation.zip
   cd 2025_Flight_Management_Simulation
   ```

2. (macOS/Linux only) Make the wrapper executable if needed:

   ```bash
   chmod +x gradlew
   ```

3. Build the project. This downloads all dependencies automatically:

   ```bash
   ./gradlew build        # macOS / Linux
   gradlew.bat build      # Windows
   ```

## Running the Program

From the project root:

```bash
./gradlew run          # macOS / Linux
gradlew.bat run        # Windows
```

A window titled **Air Traffic Simulator** will open.

### Using the GUI

1. Click **Start** to create the airports and begin generating flight requests. Airports appear on the map after about a second.
2. Watch planes fly between airports. The toolbar counters and the log panel on the right update as the simulation progresses.
3. Click **End** to stop the simulation. Closing the window also shuts everything down.

> **Note:** The simulation is a single run. After pressing **End**, restart the application to run it again rather than pressing **Start** a second time.

## Project Structure

```
2025_Flight_Management_Simulation/
├── build.gradle                 # Build configuration (Java, JavaFX, PMD)
├── settings.gradle
├── gradlew / gradlew.bat        # Gradle wrapper scripts
├── saed-pmd-rules.xml           # PMD static-analysis rules
├── ToDo.txt                     # Assignment marking checklist
└── src/main/
    ├── java/edu/curtin/saed/assignment1/
    │   ├── App.java             # JavaFX entry point, GUI setup, thread pools, start/stop logic
    │   ├── data/                # Model and GUI data classes
    │   │   ├── Airport.java         # Airport ID, map icon, blocking queue of parked planes
    │   │   ├── Plane.java           # Plane ID and map icon
    │   │   ├── GuiData.java         # Shared GUI state, atomic counters, thread-safe updates
    │   │   ├── GridArea.java        # Provided: auto-scaling map component
    │   │   └── GridAreaIcon.java    # Provided: captioned icon on the map
    │   ├── tasks/               # Concurrent tasks
    │   │   ├── AirportController.java  # One per airport; consumes flight requests
    │   │   ├── FlightTask.java         # Moves a plane across the map
    │   │   └── InServiceTask.java      # Services a landed plane and returns it to the airport
    │   └── dontchange/          # Provided classes, do not modify
    │       ├── StandardFlightRequests.java  # Generates random flight requests via a pipe
    │       └── StandardPlaneServicing.java  # Simulates servicing time (1–5 s)
    └── resources/
        ├── airport.png
        └── plane.png
```

## How It Works

Each flight follows this lifecycle:

1. **Request:** an airport's `StandardFlightRequests` generator thread writes a random destination ID to a pipe roughly every 1–5 seconds.
2. **Queue:** a reader thread forwards each line from the pipe into the airport's internal `BlockingQueue`.
3. **Dispatch:** the `AirportController` thread takes a request, waits for an available plane from the airport's `BlockingQueue<Plane>`, and submits a `FlightTask` to the in-flight thread pool.
4. **Flight:** `FlightTask` moves the plane in small steps (every 100 ms) towards the destination, updating the GUI via `Platform.runLater`.
5. **Service:** on landing, an `InServiceTask` is submitted to the servicing pool. After servicing (1–5 s) the plane is added to the **destination** airport's queue, ready for its next flight.

### Concurrency Design

- **Thread pools** (`ExecutorService`): separate fixed pools for airport controllers, in-flight planes, and in-service planes.
- **Blocking queues:** each airport holds its parked planes and incoming flight requests in `BlockingQueue`s, so a request simply waits until a plane is free.
- **Thread safety:** status counters use `AtomicInteger`; shared GUI structures are protected with a `ReentrantReadWriteLock`; all JavaFX node updates run on the JavaFX Application Thread.
- **Graceful shutdown:** a poison-pill message ends the airport consumer loop, helper threads are interrupted, and pools are shut down with a timeout before falling back to `shutdownNow()`.

## Configuration

Simulation parameters are constants at the top of `App.java`:

| Constant           | Default | Meaning                          |
| ------------------ | ------- | -------------------------------- |
| `nAirports`        | 10      | Number of airports               |
| `nPlanesAtAirport` | 10      | Planes initially at each airport |
| `updatesEveryMs`   | 100     | GUI refresh interval (ms)        |

Plane speed is set by `speed` in `FlightTask.java`, and the grid size by the `GridArea(10, 10)` call in `App.start()`.

## Code Quality (PMD)

The project uses PMD 7.15.0 with the course ruleset (`saed-pmd-rules.xml`). Run the checks with:

```bash
./gradlew pmdMain
```

Results are printed to the console and written to `build/reports/pmd/`.

## Troubleshooting

| Problem                                                         | Fix                                                                                            |
| --------------------------------------------------------------- | ---------------------------------------------------------------------------------------------- |
| `Unsupported class file major version` or Gradle fails to start | Your JDK is too old or too new for the wrapper; use JDK 17 or newer and check `JAVA_HOME`.     |
| `Permission denied: ./gradlew`                                  | Run `chmod +x gradlew`.                                                                        |
| Dependency download fails                                       | Check your internet connection or proxy settings; the first build needs network access.        |
| No window appears on Linux over SSH or in a container           | JavaFX needs a display; run on a machine with a desktop environment or configure X forwarding. |
| Icons are missing                                               | Make sure `airport.png` and `plane.png` are present in `src/main/resources/`.                  |

## Notes for Markers and Reviewers

- Files under `dontchange/` are supplied by the course and must not be edited.
- `GridArea.java` and `GridAreaIcon.java` are supplied support classes.
- `bin/`, `build/` and `.gradle/` are generated by the build and can be deleted; they are recreated by `./gradlew build`.
- The zip contains a large JVM heap dump (`java_pid3820.hprof`, ~770 MB). It is a leftover debugging artefact, not part of the program, and should be deleted before submitting or sharing the project.
