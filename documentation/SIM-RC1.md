<!-- Developed by Prof. Dr. Bishnu Prasad Gautam
Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan -->

# JyaPRaS-Sim v0.1.0-RC1 — scientific correctness checkpoint

Prerequisite: accepted v0.0.9.1 Git tag and clean software tree. Untracked scenarios and evidence are preserved. Use Install-ArtifactRelease.ps1 with the RC1 archive, then Test-ReleaseCandidate.ps1. This is a release candidate, not a frozen stable scientific release. JavaFX native access is retained. The Windows Java 26 / JavaFX / PowerShell regression is mandatory before acceptance.

## Transaction model (E07)
RevisionTransactions is an in-memory synchronized wrapper around an immutable design and reservation ledger. A version is an epoch UUID and monotonic revision. Successful new reservations and releases increment the revision; no-op, denied, stale and conflicting requests do not. Exact retries of an accepted transaction ID and payload return the original historical result even if the revision has advanced; callers must read current version/grants to obtain current state. Altered payloads using a recorded transaction ID are rejected. Old epochs are fenced before retry lookup. An epoch may rotate only when no grants exist and the token is current. History is bounded to 100,000 accepted commands per epoch; a full history rejects new commands. Request IDs can be reused after release with a new current transaction ID. This is a local transaction reference implementation, not a distributed wire protocol, persistent log, lease, or crash-recovery mechanism. The legacy GUI still uses the original ledger.

## Abstract admission oracle (E01)
AdmissionOracle independently enumerates simple directed paths and computes the maximum deliverable energy for an incoming request conditional on already feasible fixed grants. It reconstructs residual source, edge and switch resources and source horizon budgets, then checks each path without calling PathAnalysis, EnergyPath, FixedPathBound or the admission solver. The request is unsplit, has a fixed route, and is allowed to distribute delivery across slots. Bounds: 200 devices, 10,000 slots, 100,000 search visits; resource exhaustion raises an exception, not infeasibility. Existing grants must be valid, distinct, and non-overlapping with the incoming request identity. The oracle is not a global multi-request optimizer or an oracle for nonlinear regulated-DC electrical constraints. Comparisons use full candidate enumeration (not truncated K).

## Exclusive trace checking
ExclusiveVerifier converts immutable exclusive-cable traces into the independent shared trace representation, verifies disjoint cable use and per-grant readings/balance, then independently checks physical-model equations, route continuity, switching, aggregate device limits, and total balance. It requires an acyclic active route union, conservatively rejecting cyclic unions. Both shared and exclusive sensitivity traces are checked before export. These checks do not prove optimality of rejected requests or real electrical safety.

## Suite export
Run-FinalSuite.ps1 integrates the local E07 and abstract E01 checks. P1-C retains PARTIAL.txt: no distributed E07 validation and E08 provenance/permission pending. P2-C produces eight deterministic experiment categories. Export-ManuscriptPackage.ps1 accepts an RC1 suite run directory or an existing batch campaign directory. Suite exports label development/partial runs, preserve linked raw traces, include SHA256 manifest and evidence index, and generate deterministic SVG/LaTeX previews without fictitious confidence intervals. P1-C exports E06 preview and PFP audit CSV; full P1-C publication figure set remains incomplete. P2-C previews report delivery alongside loss to avoid comparing unlike service levels.

## Release gate
1. Complete Test-ReleaseCandidate.ps1 on Windows; verify RC1 and exclusive check counts, prior regressions, JavaFX compilation, and warning-free startup.
2. Verify identical deterministic trace/oracle outputs on repeated execution; timings and run IDs may vary.
3. Review the research assumptions, PFP provenance, scope of E07, and formal experiment configurations with the manuscript team. Keep partial markers until claims and evidence align.
4. Freeze source only after release acceptance, and execute formal research campaigns from the frozen version. Do not report development smoke checks as scientific results.
5. Preserve standalone architecture and defer native Jyaguchi-Next service delivery integration to the post-freeze service milestones (mandatory for the proposed v1.0.0 target).
