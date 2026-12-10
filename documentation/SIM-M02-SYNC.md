<!-- Developed by Prof. Dr. Bishnu Prasad Gautam
Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan -->

# SIM-M02-SYNC v0.0.3.6

Physical and Graph share the immutable Design. On entering Cable-Aware after an abstract edit, confirm synthetic completion. Matching IDs and endpoints retain electrical cable parameters; new cables use 48 V device defaults, 14 AWG copper, 5 m and configured current limits derived from the abstract capacity. These are NOT safety ratings. Existing electrical device types persist where IDs match. Abstract efficiencies and horizon energy budgets are not inferred as electrical properties. On returning from an edited electrical model, the conservative projection replaces the abstract document; disabled incident links remain visible at zero capacity. A graph that exceeds available electrical ports is rejected without replacing the electrical network. Legacy Figure 5 may exceed single-input load ports. Separate .jyp/.jye persistence remains. Save both if required.

Design/View menus provide live cable drag toggle and snap grid. Live drag is default; disabling it defers cable redraw until release, never disconnects ports. Cable-Aware Design menu toggles orthogonal routing; selected cable inspector edits or clears one visual waypoint. Visual routing and waypoint options are session-only. Electrical length remains fixed regardless of screen movement. No scaled length, undo/redo, group editing, unified persistence, concurrent operation or safety certification.

Test-Studio-Sync.ps1 runs all 246 earlier headless assertions and 25 sync assertions, then JavaFX compilation. Interactive Windows acceptance remains required.
