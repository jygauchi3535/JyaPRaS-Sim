<!-- Developed by Prof. Dr. Bishnu Prasad Gautam
Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan -->

# v0.0.3.6.1 — monitor and early control preview

Cable-aware: visually order occupied ports by peer position without changing IDs; default orthogonal routing; resizable power, projected energy, voltage, current, utilization, results and event tabs. Analyze delivery or Simulation > Concurrent delivery. Batch input is one source,appliance,delivered_W row per request; caller order, exclusive cable use, shared device limits. Switches require an explicit allowed IN/OUT pair, otherwise blocked. Switch pair configuration is session-only and is cleared when a network is loaded or synchronized. ERO administrative control remains supported. Comparison and graph generation are baseline operations and do not encode programmed switch pairs. No continuous execution or physical actuation.

Graph ReservationLedger is a headless early SIM-M03/M04 component: fixed-path slot allocation, aggregate source and link capacities, horizon budget, pair compatibility, atomic grant/reject and release. No graphical ledger yet. Existing abstract engine and graph results unchanged. Electrical batch does not support shared cable currents. Charts show static modeled power and projected constant-demand energy, not elapsed simulation or measured data. No electrical safety validation.

Validation: 271 previous plus 24 control checks passed under JDK 21; JavaFX compilation, Windows installation and manual GUI acceptance pending. Run scripts/Test-Studio-MonitorControl.ps1 before accepting. No manuscript experiments executed.
