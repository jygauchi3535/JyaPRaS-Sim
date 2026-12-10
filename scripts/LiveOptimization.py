# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
"""Bounded configuration MILP; fixed-current GP in convex log coordinates."""
import csv, json, sys, platform
from pathlib import Path
import numpy as np
import scipy
from scipy.optimize import milp, Bounds, LinearConstraint, minimize
from scipy.special import logsumexp

def read(path):
    with path.open(newline='', encoding='utf-8') as f: return list(csv.DictReader(f))
def write(path, rows):
    with path.open('w', newline='', encoding='utf-8') as f:
        w=csv.DictWriter(f, fieldnames=list(rows[0])); w.writeheader(); w.writerows(rows)
def choose(root, objective):
    rows=read(root/'configurations.csv'); n=len(rows)
    g=np.array([float(r['grants']) for r in rows]); d=np.array([float(r['delivered_W']) for r in rows]); l=np.array([float(r['loss_W']) for r in rows]); s=np.array([float(r['solar_W']) for r in rows]); ones=np.ones(n)
    a=[ones]; low=[1.]; high=[1.]; selected=None; stages=[]
    # Lexicographic priorities, tolerance only for continuous objectives.
    orders={'admission':[g,d,-l,s], 'energy':[d,g,-l,s], 'renewable':[g,d,s,-l], 'loss':[d,-l,g,s]}
    for score in orders[objective]:
        scale=max(1.,np.max(np.abs(score))); normalized=score/scale
        res=milp(-normalized,integrality=ones,bounds=Bounds(np.zeros(n),ones),constraints=LinearConstraint(np.array(a),low,high),options={'mip_rel_gap':0.,'time_limit':60})
        if not res.success or res.x is None: raise RuntimeError(str(res.message))
        selected=int(np.argmax(res.x)); assert abs(res.x[selected]-1)<1e-6 and abs(sum(res.x)-1)<1e-6
        eligible=np.ones(n,dtype=bool)
        for v,lo,hi in zip(a,low,high): eligible &= (v>=lo-1e-10)&(v<=hi+1e-10)
        expected=float(np.max(normalized[eligible])); actual=float(normalized[selected]);
        if not eligible[selected] or abs(expected-actual)>1e-8: raise RuntimeError('Enumeration oracle disagrees with MILP')
        a.append(normalized); low.append(actual-1e-9); high.append(actual+1e-9)
        stages.append({'objective':actual*scale,'gap':float(res.mip_gap)})
    (root/'selected.txt').write_text(str(rows[selected]['id']),encoding='utf-8')
    (root/'milp.json').write_text(json.dumps({'objective':objective,'configuration_count':n,'stages':stages,'enumeration_oracle':'PASS'},indent=2),encoding='utf-8')

def gp(root, percent):
    rows=read(root/'gp-input.csv'); L=np.array([float(r['length_m']) for r in rows]); I=np.array([float(r['current_A']) for r in rows]); A=np.array([float(r['area_mm2']) for r in rows]); rho=np.array([float(r['rho']) for r in rows]); V=np.array([float(r['volts']) for r in rows]); floor=np.array([float(r['floor_V']) for r in rows]);
    if np.any(V<=floor): raise ValueError("Active cable has no voltage-drop margin")
    B=float(L@A)*percent/100.; coeff=2*rho*L*I**2; lower=np.maximum(.1,2*rho*L*I/(V-floor)); upper=np.full(len(L),50.)
    if not np.all(np.isfinite(lower)) or np.any(lower>upper) or L@lower>B+1e-9: raise ValueError('Infeasible budget or voltage floor for GP')
    # Convex log objective and log-sum-exp volume constraint. Voltage floors become box bounds.
    fun=lambda z: logsumexp(np.log(coeff)-z)
    jac=lambda z: -np.exp(np.log(coeff)-z-fun(z))
    cons=lambda z: np.log(B)-logsumexp(np.log(L)+z)
    cjac=lambda z: -np.exp(np.log(L)+z-logsumexp(np.log(L)+z))
    span=float(L@(upper-lower)); start=lower+(upper-lower)*min(1.,max(0.,(B-L@lower)/span)) if span>0 else lower.copy()
    res=minimize(fun,np.log(start),jac=jac,method='SLSQP',bounds=list(zip(np.log(lower),np.log(upper))),constraints=[{'type':'ineq','fun':cons,'jac':cjac}],options={'ftol':1e-12,'maxiter':1000})
    if not res.success: raise RuntimeError(res.message)
    x=np.exp(res.x)
    # Independent water-filling KKT oracle, including active box constraints.
    lo,hi=0.,1.
    def alloc(lam): return np.clip(np.sqrt(coeff/(L*lam)),lower,upper)
    if B>=L@upper: oracle=upper
    else:
        while L@alloc(hi)>B+1e-10: hi*=2
        for _ in range(160):
            mid=(lo+hi)/2
            if L@alloc(mid)>B: lo=mid
            else: hi=mid
        oracle=alloc(hi)
    loss=lambda a: float(np.sum(coeff/a))
    if L@x>B+1e-6*max(1,B) or np.any(x<lower-1e-7) or np.any(x>upper+1e-7) or abs(loss(x)-loss(oracle))>1e-6*max(1,loss(oracle)): raise RuntimeError('GP feasibility or KKT oracle mismatch')
    write(root/'gp-areas.csv',[dict(cable=r['cable'],old_area_mm2=a,new_area_mm2=b,frozen_current_A=i,old_loss_W=c/a,new_loss_W=c/b) for r,a,b,i,c in zip(rows,A,x,I,coeff)])
    (root/'gp.json').write_text(json.dumps(dict(budget_cm3=B,used_cm3=float(L@x),baseline_fixed_current_loss_W=loss(A),optimized_fixed_current_loss_W=loss(x),oracle_loss_W=loss(oracle),oracle='PASS',solver='SLSQP convex log GP'),indent=2),encoding='utf-8')
if __name__=='__main__':
    root=Path(sys.argv[1]); mode=sys.argv[2]
    (root/'python-environment.json').write_text(json.dumps(dict(python=sys.version,platform=platform.platform(),scipy=scipy.__version__,numpy=np.__version__),indent=2),encoding='utf-8')
    if mode=='milp': choose(root,sys.argv[3])
    elif mode=='gp': gp(root,float(sys.argv[3]))
    else: raise ValueError(mode)
