# TRACE
Transmission of Real-time Acquisitions over CAN & EIA-485

TRACE streams motion capture data (Codamotion **or** Optitrack), XSens inertial data and
time stamps to an ADwin real-time system, where [DOCoMETRe](https://github.com/fbuloup/DOCoMETRe)
inserts them in its real-time process.

| ADwin system | CAN (IXXAT USB-to-CAN) | EIA-485 (USB-to-RS485 adapter) |
|---|---|---|
| ADwin-Pro I + Pro-CAN | yes | no |
| ADwin-Gold II + Gold II-CAN option | yes | yes |

The stream is always read by the main ADwin processor (T11 on Gold II).

## Projects

| Project | Content |
|---|---|
| `TRACE.Releng` | Parent Maven/Tycho build and target platform (`TRACE.target`, Eclipse 2025-03) |
| `fr.univamu.ism.trace.core` | Data model, sources and transports API, configuration (no UI) |
| `fr.univamu.ism.trace.core.tests` | JUnit 5 tests of the core (fragment) |
| `fr.univamu.ism.trace.ui` | Eclipse RCP 3.x application (workbench advisors, perspective, views) |
| `TRACE.feature` | Feature of the TRACE plug-ins |
| `TRACE.Releng.Product` | Product definition and archives (Windows, Linux, macOS) |
| `TRACE.Bench` | Step 0 hardware benches : ADbasic receivers, bench sender and ADbasic simulator (outside the Tycho build, see its README) |

## Build

Java 21 and Maven 3.9 are required.

```bash
cd TRACE.Releng
mvn clean verify
```

Products are written to `TRACE.Releng.Product/target/products/`.

In the Eclipse IDE (Eclipse for RCP and RAP Developers), import the projects, open
`TRACE.Releng/TRACE.target` and click *Set as Active Target Platform*.
