# JyaPRaS-Sim
# Developed by Prof. Dr. Bishnu Prasad Gautam
# Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
# Project: Jyaguchi Research Ecosystem
# https://github.com/jygauchi3535/JyaPRaS-Sim
import sys, csv, json, zipfile, hashlib, xml.etree.ElementTree as ET
from pathlib import Path
from PublicationPackage import package
root,run=map(Path,sys.argv[1:]);z=package(root,run,'P2-C');n=0
with zipfile.ZipFile(z) as f:
    assert f.testzip() is None;n+=1
    manifest=json.loads(f.read('manifest.json'))
    assert set(manifest)==set(f.namelist())-{'manifest.json'};n+=1
    assert all(hashlib.sha256(f.read(k)).hexdigest()==v for k,v in manifest.items());n+=1
    svgs=[k for k in manifest if k.endswith('.svg') and k.startswith('figures/')];assert svgs;n+=1
    for k in svgs:ET.fromstring(f.read(k))
    n+=1
    assert b'DEVELOPMENT' in f.read('README.md');n+=1
    assert f.read('datasets/summary.csv')==(run/'summary.csv').read_bytes();n+=1
    assert b'\\begin{tabular}' in f.read('tables/campaign-statistics.tex');n+=1
    assert any(k.startswith('raw-evidence/Development/') and k.endswith('VERIFIED.txt') for k in manifest);n+=1
    assert any(k.startswith('raw-evidence/Optimization/') and k.endswith('gp-preview.jye') for k in manifest);n+=1
    assert all(r['status']=='PASS' for r in csv.DictReader((run/'summary.csv').open()));n+=1
print('PUBLICATION_PACKAGE_CHECKS_PASS='+str(n));print('Evidence package: '+str(z))
