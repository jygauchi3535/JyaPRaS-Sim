<!-- Developed by Prof. Dr. Bishnu Prasad Gautam
Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan -->

# SIM-M02 / v0.0.3 — Studio first editor

Windows x64, Java 26, Gradle 9.8.1. JavaFX 26.0.2 modules resolved from Maven Central by the separate `studio` Gradle project. The existing root build, Java sources, and scripts are not overwritten. The first build requires network access or cached modules. Launch via `scripts/Start-Studio.ps1`; root `gradle run` remains the bootstrap intentionally.

## Manual acceptance
1. Start Studio. Figure 5 should appear with S, A, B, D and four directed links.
2. Click Analyze: A 7.448 Wh infeasible, B 10.000 Wh feasible, B highlighted. Set K=1 and repeat: no feasible evaluated candidate.
3. Click a1; set capacity to 12 W and Apply; analyze: A becomes feasible.
4. New, add a source/router/load from palette and click canvas to place each. Move devices. Connect source to router then router to load. Invalid source input/load output must be rejected. Dedicated regulated port pair is allocated per link.
5. Save as .jyp; reopen; topology, positions, source budgets and link properties must match. Delete a device; incident links must disappear. Analyze again.
6. Capture screenshots and record observed results. Do not mark GUI accepted until manual checks pass.

## Model boundaries
Same immutable SIM-M01 Infrastructure, EnergyPath, EnergyRequest, FixedPathBound. Single request, constant source/link budgets, empty ledger, compatible switch states assumed. Exhaustive bounded small-graph enumeration followed by efficiency ranking and top K evaluation; not a scalable k-shortest-path implementation. No physical power flow, reservations, switching dynamics, separate information-plane editing, or JPRSP execution. Switch palette is only router abstraction pending SIM-M03. File format is versioned UTF-8 tab-separated records (.jyp), not JSON; JSON migration is deferred to avoid additional parser dependencies. Analysis request controls are not persisted. Dragging moves node; incident edges update on release. No GUI result is a physical measurement. The existing core remains independent of JavaFX for Jyaguchi-Next integration.

## Verification status
Standalone Java 21 core compilation and 15 SIM-M01 plus 20 SIM-M02 checks executed successfully in package preparation. JavaFX dependencies unavailable in preparation environment, so Studio compilation, Windows scripts and manual GUI tests remain pending. No E01–E09 experiment claims.
