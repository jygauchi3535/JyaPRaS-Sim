# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
"""Research comparison and exact fixed-current GP cable sizing."""
import sys, json, platform
from pathlib import Path
import numpy as np
import scipy
from AdmissionMILP import load, read, write, verify, solve, TOL

def gp():
    rows=[]
    for budget in (40,60,100,150,200):
        L=np.array([10.,5.,2.]); I=np.array([4.,2.,1.]); rho=.01724
        uniform=np.full(3,budget/L.sum()); optimal=budget*I/np.dot(L,I)
        lower=2*rho*np.dot(L,I)**2/budget
        loss=lambda a:float(np.sum(2*rho*L*I**2/a))
        assert abs(np.dot(L,optimal)-budget)<TOL and abs(loss(optimal)-lower)<TOL
        for method,a in [('uniform',uniform),('analytic_gp',optimal)]:
            rows.append(dict(budget_cm3=budget,method=method,area1_mm2=a[0],area2_mm2=a[1],area3_mm2=a[2],lossW=loss(a),budgetUsed_cm3=float(np.dot(L,a)),lowerBoundW=lower))
    return rows

def main(root,mode):
    rows=[]
    if mode=='gp':rows=gp()
    else:
        for d in sorted(root.iterdir()):
            if not d.is_dir() or not (d/'links.csv').exists():continue
            data=load(d)
            for k in ((1,2) if mode=='random' else (1,2,10000)):
                g=verify(data,read(d/f'greedy-{k}.csv'))
                if mode!='milp':rows.append(dict(fixture=d.name,algorithm='greedy',K=k,**g,solverSeconds='',gap='',objective=g['grants']))
                if mode!='greedy':
                    trace,sec,gap,obj=solve(data,k); a=verify(data,trace)
                    assert abs(obj-a['grants'])<TOL and a['grants']>=g['grants']
                    write(d/f'milp-{k}.csv',trace,['request','source','edges','slot','deliveredW'])
                    rows.append(dict(fixture=d.name,algorithm='milp',K=k,**a,solverSeconds=sec,gap=gap,objective=obj))
        expected={'greedy':24,'milp':24,'compare':48,'random':120}[mode];assert len(rows)==expected,(len(rows),expected)
    assert rows
    write(root/'summary.csv',rows,list(rows[0]));(root/'environment.json').write_text(json.dumps(dict(python=sys.version,platform=platform.platform(),numpy=np.__version__,scipy=scipy.__version__,mode=mode,slotHours=.5,tolerance=TOL),indent=2))
    print('VERIFIED_RUNS='+str(len(rows)))
if __name__=='__main__':main(Path(sys.argv[1]),sys.argv[2])
