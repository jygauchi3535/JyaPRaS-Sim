# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
"""Sparse binary candidate-path allocation. Exact only for the conservative
linear model and generated paths, not nonlinear loss optimality."""
import csv, json, sys, time, platform
from pathlib import Path
import numpy as np
import scipy
from scipy.optimize import milp, Bounds, LinearConstraint
from scipy.sparse import coo_matrix, csr_matrix, vstack

def read(path):
    with path.open(encoding='utf-8', newline='') as f:
        return list(csv.DictReader(f))

def solve(root, objective, solar_floor=0.):
    if not np.isfinite(solar_floor) or solar_floor<0: raise ValueError("Invalid solar floor")
    weights={r["request"]:float(r["weight"]) for r in read(root/"priorities.csv")} if (root/"priorities.csv").exists() else {}
    rows=read(root/'path-candidates.csv'); resources=read(root/'path-resources.csv'); coefficients=read(root/'path-coefficients.csv')
    n=len(rows); m=len(resources); stages=[]; chosen=[]; start=time.perf_counter()
    if n:
        idx={r['resource']:i for i,r in enumerate(resources)}
        cap=np.array([float(r['capacity']) for r in resources]); scale=np.maximum(cap,1e-12)
        ri=np.array([idx[r['resource']] for r in coefficients]); ci=np.array([int(r['id']) for r in coefficients]); vals=np.array([float(r['coefficient']) for r in coefficients])/scale[ri]
        a=coo_matrix((vals,(ri,ci)),shape=(m,n)).tocsr(); lower=np.full(m,-np.inf); upper=cap/scale
        g=np.ones(n); d=np.array([float(r['delivered_W']) for r in rows]); l=np.array([float(r['loss_bound_W']) for r in rows]); s=np.array([float(r['solar_W']) for r in rows]); w=np.array([weights.get(r['request'],1.) for r in rows]); orders={'priority':[w,g,d,-l,s],'admission':[g,d,-l,s],'energy':[d,g,-l,s],'renewable':[g,d,s,-l],'loss':[d,-l,g,s]}
        if solar_floor>0:
            norm=max(1.,solar_floor,float(np.max(s))); a=vstack([a,csr_matrix((s/norm).reshape(1,-1))],format="csr"); lower=np.append(lower,solar_floor/norm); upper=np.append(upper,np.inf)
        for score in orders[objective]:
            norm=max(1.,float(np.max(np.abs(score)))); c=score/norm
            res=milp(-c,integrality=g,bounds=Bounds(np.zeros(n),g),constraints=LinearConstraint(a,lower,upper),options={'time_limit':60,'mip_rel_gap':0.})
            if not res.success or res.x is None: raise RuntimeError(str(res.message))
            x=np.rint(res.x)
            if np.max(np.abs(x-res.x))>1e-6 or np.any(a@x>upper+1e-7) or np.any(a@x<lower-1e-7): raise RuntimeError('Rounded solution violates MILP constraints')
            value=float(c@x); a=vstack([a,csr_matrix(c.reshape(1,-1))],format='csr'); lower=np.append(lower,value-1e-8);upper=np.append(upper,value+1e-8)
            stages.append(dict(objective=value*norm,gap=float(res.mip_gap),status=int(res.status)))
        chosen=np.flatnonzero(x).tolist()
    elif solar_floor>0: raise RuntimeError('Infeasible solar floor: no candidates')
    (root/'path-selected.txt').write_text(''.join(f'{i}\n' for i in chosen),encoding='utf-8')
    (root/'path-milp.json').write_text(json.dumps(dict(objective=objective,solar_floor_W=solar_floor,candidates=n,resources=m,selected=len(chosen),stages=stages,solve_seconds=time.perf_counter()-start,scipy=scipy.__version__,python=platform.python_version(),scope='Conservative linear candidate model; no nonlinear global optimality'),indent=2),encoding='utf-8')
if __name__=='__main__': solve(Path(sys.argv[1]),sys.argv[2],float(sys.argv[3]) if len(sys.argv)>3 else 0.)
