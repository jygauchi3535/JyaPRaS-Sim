# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
"""Independent per-slot PFP pattern audit, on existing verified fixture traces."""
import csv,sys,math
from pathlib import Path
from collections import defaultdict
from AdmissionMILP import read,load,verify,TOL
root=Path(sys.argv[1]); rows=[]
for d in sorted(root.iterdir()):
    if not d.is_dir() or not (d/'links.csv').is_file():continue
    for trace in sorted(d.glob('greedy-*.csv'))+sorted(d.glob('milp-*.csv')):
        data=load(d); raw=read(trace); result=verify(data,raw)
        if d.name=='pfp-direct' or d.name.startswith('routed-'):
            expected={(r,t):float(a['maxW']) for r,a in data[2].items() for t in range(int(a['first']),int(a['last'])+1)}
            actual=defaultdict(float)
            for z in raw:actual[z['request'],int(z['slot'])]+=float(z['deliveredW'])
            deficit=sum(abs(v-actual[k]) for k,v in expected.items())/sum(expected.values())
            if d.name=='pfp-direct' and (abs(deficit)>TOL or result['grants']!=9 or abs(result['deliveredWh']-380)>TOL):raise AssertionError('E08 pattern mismatch')
            rows.append(dict(fixture=d.name,trace=trace.name,pattern_deficit=deficit,**result))
with (root/'pattern-audit.csv').open('w',encoding='utf-8',newline='') as f:
    w=csv.DictWriter(f,fieldnames=list(rows[0]));w.writeheader();w.writerows(rows)
print('PFP_PATTERN_TRACES_VERIFIED='+str(len(rows)))
