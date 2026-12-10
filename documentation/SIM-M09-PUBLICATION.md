<!-- Developed by Prof. Dr. Bishnu Prasad Gautam
Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan -->

# v0.0.9 — Research dashboard and publication management
Development candidate; do not begin formal experiments until the v0.1.0 freeze.

Batch campaign now accepts `gp` and `hybrid` in addition to the three previous methods. GP sizes the greedy plan; hybrid uses the bounded configuration MILP with admission objective and then GP. Both use 100% active conductor volume and preserve the original topology. GP and hybrid retain the 12-request/10,000-configuration prototype limits (GP itself has the 12-request limit). Use small workloads; failures are recorded and excluded from conditional means. Different active cable sets can produce different active volume budgets. The batch timing includes nested evidence export and replay for GP/hybrid and is not a pure solver benchmark. Independent verification is performed against the modified network and its result traces, with a separate evaluated.jye. Linked solver evidence is preserved.

After a completed campaign, click Publication package to inspect statistics in a table, select P1-C or P2-C, and generate a ZIP. The package contains SVG charts per family/size/intensity/metric, LaTeX tables, copied datasets, raw campaign and linked solver evidence, source index and SHA256 manifest. Development packages are visibly marked DEVELOPMENT; research packages remain RESEARCH-UNREVIEWED. Manuscript selection is a label, not a claim of relevance or scientific acceptance. No failure imputation, no global optimum claims, no physical safety claims. For publication, compare loss only at comparable delivered demand and inspect the material budget and failure rates.

CLI: `scripts/Export-ManuscriptPackage.ps1 -RunDirectory <completed campaign directory> -Manuscript P2-C`.
Output: `temp/manuscript-packages`. Existing evidence never overwritten.

Validation: `scripts/Test-Publication.ps1`, followed by Studio startup and a default development campaign. The new Python exporter uses only standard library. Existing SciPy remains necessary for solvers and campaign statistics.

Deferred: full P1-C E01–E09 campaign integration, coupled multi-slot scheduler, automatic sensitivity/ablation batch orchestration, scalable path hybrid, cancellation/resume, standalone dashboard browsing, Windows JavaFX runtime verification. No scientific freeze yet.
