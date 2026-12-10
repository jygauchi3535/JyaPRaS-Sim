<!-- Developed by Prof. Dr. Bishnu Prasad Gautam
Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan -->

# v0.0.7 — Advanced optimization (development candidate)

Prerequisite: v0.0.6.4 accepted software baseline, including BUG-0064-01 root-field hotfix. This package contains the hotfix permanently. No formal manuscript experiments are required for development acceptance.

Open a JYE scenario, enable appliance profiles, keep the power system stopped, and use Cable-Aware Infrastructure > Optimization tools > Advanced (or Optimization > Advanced optimization).

Modes:
- `priority`: maximize sum of admitted positive request weights; tie-break by count, delivered W, conservative loss bound, solar W. Enter load ID,weight per line; unspecified loads weight 1.
- `renewable`: sweep minimum solar delivered power (W), e.g. `0,30,80,110`. Maximize delivered W then minimize conservative loss bound. Infeasible linear-model points are explicitly labeled, not zero-loss results. This is an epsilon-constraint exploration, not a proven nonlinear Pareto frontier.
- `budget`: independent GP runs on greedy fixed routes with active conductor material budget percentages (e.g. `75,100,125`). Replays each configuration. A solver error aborts the sweep and writes FAILURE; a completed but infeasible nonlinear replay is labeled REPLAY_REJECTED. Inactive cables unchanged.
- `dispatch`: independent time slots, each row `hours,solar capacity multiplier,demand multiplier`, e.g. `0.5,1,1` then `0.5,0,1`. Solar power limit scales relative to original; zero disables solar. All demands scale uniformly. Priority path MILP runs independently in each slot; delivered Wh and loss Wh are power multiplied by hours. No storage, inter-slot energy budgets, predictive scheduling, time-dependent GUI animation, or persistent optimized schedules. This is offline simulated reallocation, not live physical control.

All advanced modes use copies of the current infrastructure. No automatic application to canvas. Existing live plan application is unchanged. Evidence: `evidence/Optimization/SIM-M07-ADVANCED/`. Advanced CSV summaries, baseline, requests, priorities, input parameters, source fingerprints, per-trial path traces, nonlinear cable readings, solver metadata, linked GP run directories. Preserve all linked runs when exporting. Export uses `scripts/Export-ResearchEvidence.ps1`, categorized versioned archive.

Development validation: `scripts/Test-AdvancedOptimization.ps1`. Headless Java 21 validation passed 442 checks (341 original, 18 electrical experiments, 40 live optimization, 33 integrated, 10 advanced). Windows Java 26/JavaFX/PowerShell must be verified locally. The advanced GUI initially displays CSV text; richer charts, exact Pareto analysis, path-based hybrid and multi-slot coupled scheduling remain future work. Candidate generation is bounded and acyclic; loss is a linear bound, and all successful selected routes undergo nonlinear replay. No physical electrical certification.
