<!-- Developed by Prof. Dr. Bishnu Prasad Gautam
Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan -->

# SIM-M01 candidate — v0.0.2

Additive release against accepted SIM-M00 v0.0.1. Java 26 / Gradle 9.8.1 remain the workstation baseline. The original build version and bootstrap entry point are intentionally unchanged; the ZIP version is the candidate release identifier. No previous evidence or backup script is replaced.

## Infrastructure model
Immutable graph snapshot; device IDs, directional regulated ports, directed links, link efficiency and input capacity; display coordinates do not affect mathematical behavior. One link per port is a provisional design restriction; multiple links require distinct ports. SOURCE, ROUTER, LOAD only. Request descriptor uses inclusive zero-based slots, Wh and W. Fixed-path residual bound accepts caller-supplied source and link residuals and compatibility predicate. It does not reserve capacity, enforce concurrent ledgers, or derive physical feasibility. No AC or storage. The model rejects nonfinite inputs, invalid paths and invalid link residuals. Numerical tolerance in fixture 1e-8.

## Integration direction
Pure Java model is shared by headless CLI and future JavaFX Studio; keep JavaFX outside core. Later define versioned JSON infrastructure schema, model editing commands, event stream, and capability descriptors. Jyaguchi-Next integration adapter should package signed client JAR and descriptors following the actual Jyaguchi service delivery interfaces after inspection. No integration is implemented now. JyaENe supplies demand/allocation policies; JyaPRaS returns modeled feasibility and later reservations. JQRLP is optional for computation discovery only, not electrical routing. Hardware backend must be separately authorized and protected; simulation cannot actuate devices.

## Acceptance
Run scripts/Test-SIM-M01.ps1; expect MODEL_CHECKS_PASS=15 and successful Gradle build with existing bootstrap test and new JUnit test. Figure 5 values A=7.448 Wh, B=10 Wh are analytical fixture checks, not E01-E09 results. Local Windows verification required. Original SIM-M01–M13 definitions remain unrecovered; this scope is the proposed working milestone, not a recovered historical definition. JavaFX topology editor planned for subsequent release. No protocol, GUI, physical or full simulation claims.
