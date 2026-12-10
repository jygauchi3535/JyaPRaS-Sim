# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
"""Paired seed statistics, no failed-run imputation. Student-t intervals across independent seeds."""
import csv,sys,platform
from pathlib import Path
from collections import defaultdict
import numpy as np
import scipy
from scipy.stats import t

def run(root):
    with (root/'summary.csv').open(newline='',encoding='utf-8') as f: rows=list(csv.DictReader(f))
    groups=defaultdict(list); pairs={}
    for r in rows:
        key=tuple(r[k] for k in ('family','size','intensity','method'));groups[key].append(r)
        if r['status']=='PASS': pairs[tuple(r[k] for k in ('family','size','intensity','seed','method'))]=r
    metrics={'admission_pct':lambda r:100*float(r['granted'])/float(r['requests']),'delivery_pct':lambda r:100*float(r['delivered_W'])/float(r['requested_W']),'loss_W':lambda r:float(r['loss_W']),'seconds':lambda r:float(r['seconds'])}
    def stats(v):
        n=len(v)
        if not n:return [0,'','','','']
        mean=float(np.mean(v))
        if n==1:return [n,mean,'','','']
        sd=float(np.std(v,ddof=1));h=float(t.ppf(.975,n-1)*sd/np.sqrt(n));return [n,mean,sd,mean-h,mean+h]
    with (root/'statistics.csv').open('w',newline='',encoding='utf-8') as f, (root/'paired-differences.csv').open('w',newline='',encoding='utf-8') as g:
        w=csv.writer(f);p=csv.writer(g);w.writerow(['family','size','intensity','method','metric','total','n_pass','mean','sd','ci95_low','ci95_high']);p.writerow(['family','size','intensity','method','baseline','metric','n_pairs','mean_difference','sd','ci95_low','ci95_high'])
        for key,items in sorted(groups.items()):
            for metric,fn in metrics.items():
                valid=[r for r in items if r['status']=='PASS'];w.writerow([*key,metric,len(items),*stats([fn(r) for r in valid])])
                if key[-1]!='greedy':
                    diffs=[fn(r)-fn(pairs[k]) for r in valid if (k:=(*key[:3],r['seed'],'greedy')) in pairs];p.writerow([*key,'greedy',metric,*stats(diffs)])
    (root/'statistics-method.txt').write_text(f'Python {platform.python_version()}, SciPy {scipy.__version__}; two-sided Student-t intervals across seeds; failures excluded, report counts; conditional descriptive results, no multiplicity adjustment. Absolute loss comparisons require comparable delivery.\n',encoding='utf-8')
if __name__=='__main__':run(Path(sys.argv[1]))
