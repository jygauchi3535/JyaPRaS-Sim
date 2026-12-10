# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
"""Offline exact candidate-path MILP and independent trace checks (fixed efficiency)."""
import csv, sys, math, time, json, platform
from pathlib import Path
from collections import defaultdict
import numpy as np
import scipy
from scipy.optimize import milp, Bounds, LinearConstraint
from scipy.sparse import coo_matrix
H=.5
TOL=1e-6

def read(p):
    with p.open(newline='',encoding='utf-8-sig') as f: return list(csv.DictReader(f))
def write(p,rows,fields):
    with p.open('w',newline='',encoding='utf-8') as f:
        w=csv.DictWriter(f,fieldnames=fields);w.writeheader();w.writerows(rows)
def load(d):
    E={x['edge']:x for x in read(d/'links.csv')}; S={x['source']:x for x in read(d/'sources.csv')}; R={x['request']:x for x in read(d/'requests.csv')}; P=read(d/'paths.csv'); W=defaultdict(set)
    for x in read(d/'switches.csv'):
        W[x['node']]
        if x['incoming']: W[x['node']].add((x['incoming'],x['outgoing']))
    return E,S,R,P,W

def verify(data,trace):
    E,S,R,P,W=data; errors=[]; energy=defaultdict(float); src=defaultdict(float); edge=defaultdict(float); budget=defaultdict(float); paths=defaultdict(set); pairs=defaultdict(set); seen=set(); supplied=0
    for z in trace:
        r=z['request']; s=z['source']; es=z['edges'].split(';'); t=int(z['slot']); q=float(z['deliveredW']); a=R[r]
        if not math.isfinite(q) or q<=0: errors.append('invalid power'); continue
        if (r,t) in seen: errors.append('duplicate request slot')
        seen.add((r,t));paths[r].add((s,tuple(es)))
        if s not in a['eligible'].split(';') or not int(a['first'])<=t<=int(a['last']) or q>float(a['maxW'])+TOL: errors.append('request constraint')
        nodes=[s]; p=q
        for e in es:
            if E[e]['from']!=nodes[-1]: errors.append('discontinuous path')
            nodes.append(E[e]['to'])
        if nodes[-1]!=a['destination'] or len(nodes)!=len(set(nodes)): errors.append('invalid path')
        for j in range(len(es)-1,-1,-1):
            e=es[j];p/=float(E[e]['eta']);edge[e,t]+=p
            if j and nodes[j] in W:
                pair=(es[j-1],e);pairs[nodes[j],t].add(pair)
                if pair not in W[nodes[j]]: errors.append('forbidden switch pair')
        src[s,t]+=p;budget[s]+=p*H;supplied+=p*H;energy[r]+=q*H
    for r,v in energy.items():
        if abs(v-float(R[r]['energy']))>TOL or len(paths[r])!=1: errors.append('partial or split grant')
    for (e,t),v in edge.items():
        if v>float(E[e]['capacity'])+TOL: errors.append('link capacity')
    for (s,t),v in src.items():
        if v>float(S[s]['power'])+TOL: errors.append('source power')
    for s,v in budget.items():
        if v>float(S[s]['budget'])+TOL: errors.append('source budget')
    if any(len(v)>1 for v in pairs.values()): errors.append('switch conflict')
    delivered=sum(energy.values());requested=sum(float(a['energy']) for a in R.values())
    if errors: raise AssertionError(errors)
    return dict(grants=len(energy),requests=len(R),requestedWh=requested,deliveredWh=delivered,sourceWh=supplied,lossWh=supplied-delivered,deficit=(requested-delivered)/requested,violations=0)

def solve(data,k):
    E,S,R,P,W=data; obj=[]; integ=[]; ub=[]; rows=[]; low=[]; high=[]
    def var(cost=0,binary=False,bound=np.inf):
        i=len(obj);obj.append(cost);integ.append(int(binary));ub.append(1 if binary else bound);return i
    def con(a,l=-np.inf,h=np.inf): rows.append(dict(a));low.append(l);high.append(h)
    y={r:var(-float(a['weight']),True) for r,a in R.items()}; qvars=[]; link=defaultdict(dict);source=defaultdict(dict);budget=defaultdict(dict);switch=defaultdict(dict)
    for r,a in R.items():
        select={y[r]:-1}; energy={y[r]:-float(a['energy'])}
        for p in [p for p in P if p['request']==r][:k]:
            es=p['edges'].split(';'); s=p['source']; pairs=[(E[e]['to'],(e,es[j+1])) for j,e in enumerate(es[:-1]) if E[e]['to'] in W]
            if any(pair not in W[n] for n,pair in pairs): continue
            x=var(binary=True);select[x]=1
            for t in range(int(a['first']),int(a['last'])+1):
                m=float(a['maxW']); q=var(bound=m);energy[q]=H;con({q:1,x:-m},h=0);qvars.append((q,r,p,t));g=1
                for e in reversed(es):g*=float(E[e]['eta']);link[e,t][q]=1/g
                source[s,t][q]=1/g;budget[s][q]=H/g
                for n,pair in pairs:
                    opts=switch[n,t]
                    if pair not in opts:opts[pair]=var(binary=True)
                    con({q:1,opts[pair]:-m},h=0)
        con(select,0,0);con(energy,0,0)
    for (e,t),a in link.items():con(a,h=float(E[e]['capacity']))
    for (s,t),a in source.items():con(a,h=float(S[s]['power']))
    for s,a in budget.items():con(a,h=float(S[s]['budget']))
    for opts in switch.values():con({v:1 for v in opts.values()},h=1)
    ii=[];jj=[];vv=[]
    for i,row in enumerate(rows):
        for j,v in row.items():ii.append(i);jj.append(j);vv.append(v)
    mat=coo_matrix((vv,(ii,jj)),shape=(len(rows),len(obj))).tocsc();start=time.perf_counter()
    res=milp(np.array(obj),integrality=np.array(integ),bounds=Bounds(np.zeros(len(obj)),np.array(ub)),constraints=LinearConstraint(mat,low,high),options={'time_limit':60,'mip_rel_gap':0})
    elapsed=time.perf_counter()-start
    if not res.success or res.x is None: raise RuntimeError(str(res.message))
    trace=[dict(request=r,source=p['source'],edges=p['edges'],slot=t,deliveredW=float(res.x[q])) for q,r,p,t in qvars if res.x[q]>1e-8]
    return trace,elapsed,float(res.mip_gap),-float(res.fun)

def main(root):
    results=[]
    for d in sorted(root.iterdir()):
        if not d.is_dir() or not (d/'links.csv').exists():continue
        data=load(d)
        for k in (1,2,10000):
            trace=read(d/f'greedy-{k}.csv');a=verify(data,trace);results.append(dict(fixture=d.name,algorithm='greedy',K=k,**a,solverSeconds='',gap='',objective=a['grants']))
            trace,seconds,gap,objective=solve(data,k);a=verify(data,trace);assert abs(objective-a['grants'])<TOL;assert a['grants']>=results[-1]['grants'];write(d/f'milp-{k}.csv',trace,['request','source','edges','slot','deliveredW']);results.append(dict(fixture=d.name,algorithm='milp',K=k,**a,solverSeconds=seconds,gap=gap,objective=objective))
    assert len(results)==48, 'Expected eight fixtures and six runs each'
    assert all(x['grants']==9 and abs(x['deliveredWh']-380)<TOL and abs(x['lossWh'])<TOL for x in results if x['fixture']=='pfp-direct')
    assert all(x['grants']==(1 if x['algorithm']=='greedy' else 2) for x in results if x['fixture']=='contention')
    assert all(x['grants']==1 for x in results if x['fixture']=='switch-conflict')
    write(root/'summary.csv',results,list(results[0]));(root/'environment.json').write_text(json.dumps(dict(python=sys.version,platform=platform.platform(),numpy=np.__version__,scipy=scipy.__version__,slotHours=H,tolerance=TOL),indent=2));print('VERIFIED_RUNS='+str(len(results)))
if __name__=='__main__':main(Path(sys.argv[1]))
