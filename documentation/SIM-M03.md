<!-- Developed by Prof. Dr. Bishnu Prasad Gautam
Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan -->

# SIM-M03 v0.0.4 — Persistent programmable switching

## Scope
One configured input/output pair per electrical switch; absent configuration blocks all paths. The electrical batch planner is unchanged (exclusive cables and aggregate device limits). Switch-aware projection retains prohibited links visually at zero capacity, and the comparison uses filtered topology. Graph reservation trial uses an independent snapshot, caller order, fixed slots, and no physical actuation or concurrent electrical feasibility guarantee. Graph editing can override projected capacities; re-project before comparing. Switch configuration is saved in .jye format version 2; legacy v1 opens fail-closed. Older releases cannot open v2. Switch pairs survive tab synchronization when the same switch ID/type remains; port assignment identity is the basis of permission. Replacing or deleting a switch removes its configuration. No continuous execution, general multi-pair switch fabric or shared-cable nonlinear solver. The original .jyp format is unchanged.

## Acceptance
Run Test-Studio-Switching.ps1 (319 standalone checks expected, then Gradle JavaFX compilation). In Cable-Aware mode configure a switch pair, verify permitted and blocked routes, save/reopen, compare models, and execute Simulation > Graph reservation trial. Trial input: source,load,Wh,maxW,firstSlot,lastSlot (zero-based inclusive). Slot horizon and duration are explicit. No scientific manuscript experiments executed. JavaFX compilation not verified in packaging environment.
