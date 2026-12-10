<!-- Developed by Prof. Dr. Bishnu Prasad Gautam
Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan -->

# P2-C — Preliminary workstation observations, 2026-12-07

Screenshot-based data supplied by user; not raw trace export. Preserve provenance. Test A shared source 110.705 W supply, 110 W delivered, 0.705 W loss; Computer 80 W and Lighting 30 W granted via Solar_PV; EV 200 W rejected, cable current or receiver voltage limit. Earlier v0.0.4 separate-source example 110.529 W supply, 110 W delivered, 0.529 W loss. Different simulator versions, not controlled ablation. Difference 0.176 W (33.27%).

CE-GAUGE-01: upstream Solar-to-Router copper cable, 5 m, 48 V nominal, configured current limit 4.1666667 A, minimum receiver voltage 43.2 V. Downstream cables 14 AWG. 18 and 22 AWG observations use 2 requests, EV unchecked. 14 AWG reference from Test A (EV requested but rejected).

|Gauge|Area mm2|Resistance ohm|Supply W|Delivered W|Loss W|Upstream current A|Upstream drop V|Upstream received V|Upstream loss W|
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
|14|2.080|0.08288|110.705|110|0.705|2.31 rounded|not measured|not measured|not measured|
|18|0.823|0.20948|111.392|110|1.392|2.321|0.486|47.514|1.128|
|22|0.326|0.52883|113.206|110|3.206|2.358|1.247|46.753|2.942|

Screenshot files: image(20261207-025138).webp (Test A), image(20261207-033521).webp (18 AWG), image(20261207-033948).webp (22 AWG). The new development fixture reproduces these rounded totals, but is not the user's saved scenario; confirm via workstation sweep. Static regulated DC model, not physical measurements.
