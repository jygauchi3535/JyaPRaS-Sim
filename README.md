# JyaPRaS-Sim — Programmable Energy Routing and Switching

Developed by Prof. Dr. Bishnu Prasad Gautam
Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan

Research platform for energy infrastructure design, simulation, optimization and reproducible experimentation.

Scientific baseline: v0.1.0 (frozen). Attribution update: v0.1.1 (development).

## Original project notes

# JyaPRaS-Sim — SIM-M00 bootstrap v0.0.1
Independent simulator under JyaENe research, aligned with P1-C v0.3. This is a scaffold, not a simulator implementation.

## Workflow
1. Run scripts/Inspect-Project.ps1; review any prior work in sibling JyaENe.
2. Run scripts/Test-Project.ps1. Java 21+ and a compatible Gradle installation are needed. Gradle Java toolchain is pinned to 21; a Java 21 installation must be discoverable. JUnit dependencies require network access on first build. Gradle wrapper is not bundled; use a trusted Gradle distribution to generate it later.
3. Review evidence/P1-C/SIM-M00/<run-id> and documentation/acceptance.md.
4. Optionally run scripts/Initialize-Git.ps1; inspect before committing (no automatic commit or remote).
5. Before future edits run scripts/Backup-Project.ps1. Stage changes outside production, review diffs, then install and test. The bootstrap installer is not an upgrade installer.

Original milestone definitions and previous implementation are not available here. Preserve SIM-M00–M13 and E01–E07; add E08/E09 only after regression. Manuscript and synchronization brief are copied unchanged. No physical or quantum claims. The PFP fixture is provisional internal material; do not publish before provenance and permission review. Do not push the manuscript or fixture to a public repository without review.
