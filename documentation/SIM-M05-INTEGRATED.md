<!-- Developed by Prof. Dr. Bishnu Prasad Gautam
Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan -->

# SIM-M05-INTEGRATED — v0.0.6.4 development candidate

Purpose: complete infrastructure integration while formal manuscript campaigns remain deferred until the stable scientific release. Previous research evidence is unchanged.

## Features

- Universal Open command in all workspaces: both `.jyp` and `.jye`, All files filter, automatic selection of graph/electrical workspace. Existing save formats remain workspace-specific. Abstract-to-electrical conversion still requires the prior confirmation and synthetic defaults.
- Profile persistence: a saved electrical scenario with applied appliance settings uses JYE v3 (`P\tdevice\twatts\tenabled`). The new loader also reads existing v1/v2. Older Studio versions cannot read v3. Preserve original scenarios and use a new filename. Opening a project never starts the power system. GP preview files restore the captured active demand profile; the full original inactive profile is preserved only when saving from the Studio appliance panel. Optimized source/route assignments remain in the evidence traces, not in the scenario format.
- Apply verified plan: explicit confirmation only, no automatic application. Current network, switches and active request list must match the original run. Decision trace is checked, then exact regulated-DC replay verifies route membership, capacities, switching, acyclic route union and power balance. GP additionally checks active material budget, area bounds, and that inactive cables and all non-area properties are unchanged. A GP/Hybrid application changes the in-memory conductor sizes; save separately. Cable thickness and symbolic flow animation use existing drawing logic. Fixed optimized replay is static, not live dispatch; editing demands or infrastructure stops it, and Start Power System returns to the normal greedy allocator. No physical control.
- Existing bounded configuration MILP (12 requests/10,000 assignments), GP, Hybrid, sensitivity/ablation and fixture tools retained. New Path MILP is a distinct tool, not a replacement or a claim of a general scalable nonlinear optimum.

## Path MILP model

Each feasible candidate unsplit source-to-load path has a binary selection variable. Generate at most 16 paths per request using bounded deterministic breadth-first traversal, at most 20,000 generated states and 64 links per path. At most 200 requests. Truncation is reported per request. Enabled switch-filtered topology must be acyclic; reject other cases explicitly. This is a single operating point, not a multi-slot reservation model.

For cable e, sending voltage V, resistance R and configured current limit Imax, set J=min(Imax, V/(2R), (V-Vfloor)/R), clipped at zero. The fixed lower efficiency bound is eta=1-RJ/V. For requested output W, recursively divide by suffix products of eta to obtain upper bounds on required input power and current along the path. Sum these bounds over selected paths; constrain cable current to J and each device's separate aggregate input/output current and power to its configured limits. At most one candidate per request and appliance. Incoming power uses the conservative sending-power bound. The loss surrogate is source input upper bound minus delivered demand. Under the model's DAG assumption, summing path bounds and respecting J guarantees the low-current branch can satisfy the receiving demand by backward induction. Nonlinear replay is still mandatory and any disagreement fails closed. The linear model may reject truly feasible combinations and its loss objective is not exact physical loss minimization.

Sparse SciPy/HiGHS binary MILP uses lexicographic admission, energy, renewable or loss-surrogate objectives. Each stage requires solver success (zero requested relative gap, subject to solver numerical tolerances and stage time limits). Independently check rounded binary solution against resource constraints in Python and selected coefficients in Java. This is not an independent comprehensive electrical oracle. Save candidate paths, coefficient matrix, capacities, path-search audit, selected indices, solver stages and actual replay traces. Large-instance scalability benchmarking remains pending. There is no joint global MILP–GP optimality claim.

## Artifact convention

- `temp/releases`: downloaded release ZIPs
- `temp/staging`: extracted installer and internal staging files
- `temp/research-evidence`: cumulative workstation exports
- `temp/development-evidence`: developer validation archives
- `temp/manuscript-packages`: future publication packages

`Initialize-ArtifactDirectories.ps1` is idempotent. `Organize-Artifacts.ps1` previews by default; `-Apply` moves recognized root-level ZIPs without overwriting. Existing staging folders remain untouched. `Install-ArtifactRelease.ps1 -ZipFile <filename>` searches the release directory then legacy flat temp, or accepts an absolute filename. `Export-ResearchEvidence.ps1` obtains Studio version from studio/build.gradle, writes to research-evidence, packages scenarios/experiments/evidence, reports SHA256. Run export only when experiments are stopped. The archive is cumulative, not automatically classified as formal manuscript evidence; validation runs and nested development archives may be included. Keep authoritative evidence backed up outside temp.

## Minimal acceptance (development, not formal experiments)

1. Accept v0.0.6.3 source in Git and tag it if not already accepted. Do not move a published tag. Installer verifies ancestry, software-only cleanliness, per-file baseline SHA, backup and payload staging. Research-only descendant commits and research files are allowed.
2. Execute `scripts/Test-IntegratedOptimization.ps1` (Gradle core tests, previous 341 headless checks, 33 new checks and JavaFX compilation). Developer also reran previous 18 electrical experiment and 40 live optimization checks separately. Linux Java 21/Python 3.13/SciPy 1.17 development tests passed; Windows Java 26/Gradle/PowerShell and graphical execution require local validation.
3. Launch Studio. From Physical Infrastructure, Open the saved `.jye` residential baseline; verify automatic Cable-Aware selection. Apply Computer 80 W and Lighting 30 W; save as a separate scenario, reopen it and verify profiles restored, system stopped.
4. Run Path MILP once with energy objective, click Apply verified plan, confirm symbolic flow and results; Stop. If testing GP application, use a copy and verify new cable sizes/flow. Do not start a large experimental campaign at this stage.
5. Accept/tag the new software only after local checks. Full manuscript experiments remain deferred until v0.1.0.

Remaining: multi-slot/scalable abstract optimization, richer objective tradeoff sweep, adaptive operation, comprehensive independent oracle, automated large-scale campaign, research dashboard/publication packaging, Windows GUI acceptance. No real-world safety certification.
