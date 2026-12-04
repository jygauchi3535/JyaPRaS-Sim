# JyaPRaS-Sim synchronization — P1-C manuscript v0.3

## Migration policy
Keep SIM-M00–M13 and E01–E07 unchanged. Inspect the actual simulator state before editing; do not assume any milestone is complete. Backup → staging → installation → testing. Do not overwrite existing evidence. No new electrical hardware, quantum backend, or dynamic load model is required for P1-C.

## Mathematical contract
- EPL: directed regulated DC service links, fixed efficiency eta in (0,1], input capacity in W. Slot duration Delta in hours; energy in Wh.
- EDLL: downward-closed compatible enabled-link sets per slot. No transient or dwell-time claims.
- ENL: one simple path per request; suffix efficiency gamma_j = product of efficiencies from link j to destination. Destination power q implies link input q/gamma_j and source input q/gamma_1.
- ETL: atomic ledger, source horizon budget, eligible source set, time window, maximum destination power, unique transaction ID, epoch/revision, idempotency. Preserve v0.2 residual-bound algorithm and independent checker. No split transactions or intermediate storage.
- EAPL: add optional PFP workload adapter. For each positive A[s,d] (W), generate one request pinned to source s, E=A[s,d]*T*Delta (Wh), max destination power=A[s,d]. Define y[s,d,path,t] as sum of destination power of matching committed transactions; also record actual modeled delivery independently. Aggregate by source, destination and slot; do not treat y as a new optimization variable. Multiple source assignments to a load are separate transactions only where compatible regulated services permit them.

## E08 — PFP analytical fixture (not yet executed)
Source presentation slide 16; provisional internal use, confirm provenance and permission before publishing. Matrix rows S1,S2,S3 and columns D1,D2,D3: [[50,20,45],[50,15,45],[50,15,90]] W. Two slots, Delta=0.5 h, same window for all nine requests. Deterministic row-major request order, unique IDs. Nine direct directed links, eta=1, capacity >= corresponding matrix entry; source power budgets [115,110,155] W and horizon budgets [115,110,155] Wh; no switch conflicts by design. Expected: nine grants, 380 Wh requested and delivered, zero modeled loss, destination totals [150,50,180] Wh, delta_A=0. Assert conservation and all independent invariants. This is not a reproduction of prior physical experiments.

## E09 — Routed PFP (new synthetic scenario, not yet executed)
Use the same nine requests and time slots, source-pinned and row-major. Directed paths s→R_A→H→d and s→R_B→H→d, with shared output bottlenecks H→d; no additional edges. Use eta=0.98 on every link; all input capacities 250 W except H→D3 swept at 100, 200, 250 W; source power and horizon budgets [200,200,250] W/Wh. Allow compatible joint switch configurations in the abstract model. Compare K=1 and K>=2 with identical tie breaking, then add a second fixture where R_A has a restricted capacity (e.g. S3→R_A=60 W) to test alternate routing. Record exact topology, source limits, seed/order and parameters. These are proposed synthetic configurations, not previous testbed specifications. Use exhaustive eligible simple-path oracle for per-request feasibility relative to the same snapshot; compare online algorithms separately from offline optimization. Do not assume improvement.

## Evidence and acceptance
- E08 expected values above must be checked using numerical tolerance (document tolerance, e.g. 1e-8 Wh for small fixtures).
- E09: compare grant count, delivered Wh, source Wh, loss Wh, pattern deficit, runtime and invariant violations. Pattern deficit = sum_{s,d,t}|A[s,d]-actual modeled delivered power[s,d,t]|/(T*sum A). Report reserved pattern deficit separately if delivery differs. Verify source and link budgets with suffix efficiencies and switch compatibility. Reject wrong-source allocations. For K-limited rejection distinguish from global infeasibility.
- Preserve run ID, code version/hash, configuration, seeds, environment, per-request and per-slot traces, invariant report and CSV summary. Report observed results, never expected values as measurements.
- E10–E15 (PV dynamics, first-order loads, communication delay, overshoot, source attribution experiments, EBPA/RBPA) deferred; add only after core validation and separate model review.
- Publications: Javaid et al., IEEE TSG, doi:10.1109/TSG.2015.2509002; Javaid et al., IEEE TII, doi:10.1109/TII.2017.2733550; Lim et al., ICCE-TW, doi:10.1109/ICCE-TW52618.2021.9603118. No reuse of physical measurements or figures.

## Thread handoff
Upload manuscript v0.3 ZIP and this brief to the simulation thread. Ask it to inspect the current repository and milestone status, produce a delta plan, implement E08/E09 after E01–E07 baseline regression, then return evidence to the manuscript thread. This document does not modify the other thread or simulator.
