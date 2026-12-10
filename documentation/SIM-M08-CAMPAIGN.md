<!-- Developed by Prof. Dr. Bishnu Prasad Gautam
Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan -->

# SIM-M08 — v0.0.8 research campaign engine

Development candidate. Do not treat smoke results as manuscript results before the software freeze. Existing JYE formats and optimization tools are unchanged. Research tools are in Cable-Aware Infrastructure. Batch campaign generates independent snapshots and does not modify the canvas. Sensitivity and Ablation shortcuts retain existing snapshot tools.

## Configuration

Save/load a Java properties file, e.g.
```
family=residential
sizes=4,16
seeds=11,12
intensities=1
methods=greedy,small-first,path-milp
```
Sizes count requests (1–200), not nodes. Family residential or campus changes synthetic cable lengths and load type. Seeded balanced rooted trees have two common sources, a shared router and randomized fanout, lengths, demands and request order. Capacity scales with reference demand; intensity scales demand but not capacities. These are synthetic regulated-DC cases, not measured installations or safety ratings. For a given seed, family, size and intensity all methods receive identical input. No claim of arbitrary topology coverage.

Methods: renewable-first shared greedy in generated order; same greedy sorted ascending demand (small-first); conservative candidate-path MILP maximizing admitted count then delivered W, loss upper bound, renewable W. Objectives differ; not an exact nonlinear loss optimum. Existing configuration MILP and GP/Hybrid are not included in this first batch comparator. Candidate generation remains bounded. Runtime includes solver process startup and nonlinear replay, excludes trace export and independent checker. It is wall-clock elapsed time, not pure solver time.

GUI defaults to development. CLI: `scripts/Run-ResearchCampaign.ps1 -Configuration <file>`; add `-Research` only after freeze. Runs up to 10,000 method evaluations; use small smoke configurations during development. No cancellation/resume yet; closing the dialog during a run is blocked. A completed run with method failures records PARTIAL.txt; inspect failed cases, never treat missing numerical values as zero. Interrupted runs may lack completion markers.

## Evidence

`evidence/Development/SIM-M08-CAMPAIGN/<run>` or `evidence/Research/SIM-M08-CAMPAIGN/<run>` contains configuration, method, source fingerprints, per-case baseline and requests, per-method traces and verification, summary.csv, statistics.csv, paired-differences.csv and statistics methodology. All numerical results are full precision. Student-t 95% intervals across seeds, n=1 has no interval; report failed runs, no imputation or multiplicity adjustment. Paired differences are method minus greedy with matched successful seeds only. Absolute loss comparisons require matched delivered power. Do not count methods or repeated intensities as independent seeds. Statistical inference assumes independent representative workloads; smoke samples are not sufficient for formal claims.

IndependentVerifier checks the supplied plan directly without invoking planner/replay/measure: request identity and completeness, unsplit routes, endpoint and switch validity, route-union acyclicity, per-route power attribution, cable current/voltage and low-current branch, device budgets, transit and global power balance. It shares the data model and constants and is not a physical validator or independent optimality oracle. Negative tests perturb supply, decisions, cable loss and source attribution.

## Acceptance

Run Test-ResearchCampaign.ps1. Expected RESEARCH_CAMPAIGN_CHECKS_PASS=17; local JavaFX compile required. Smoke tests cover 4 and 16 requests, two seeds and three methods (12 runs). A 200-request generation check does not establish 200-request solve performance. The complete E01–E09 suite, automated multi-parameter sensitivity/ablation campaigns, dashboard, publication packaging, coupled scheduling and general topology generation remain future work.
