"""Diagnostic rapide d'un fichier de domaine : morceaux (composantes faiblement connexes),
points atteignables depuis les pieds de station, points d'où l'on ne peut pas repartir.
Usage : python analyser_domaine.py domaine.txt"""
import sys
from collections import defaultdict, deque

pts, arcs, noms = {}, [], {}
for l in open(sys.argv[1], encoding="utf-8"):
    c = l.strip().split(";")
    if c[0] == "POINT":
        pts[c[1]] = (c[2], int(c[3]), c[4], c[5])
    elif c[0] == "TRONCON":
        arcs.append((c[1], c[3], c[4], "T"))
    elif c[0] == "REMONTEE":
        arcs.append((c[1], c[4], c[5], "R")); noms[c[1]] = c[2]
    elif c[0] == "PIETON":
        arcs.append((c[1], c[3], c[4], "L")); arcs.append((c[2], c[4], c[3], "L"))

voisins = defaultdict(set)
succ = defaultdict(list)
for i, a, b, s in arcs:
    voisins[a].add(b); voisins[b].add(a); succ[a].append(b)
vu, blocs = set(), []
for p in pts:
    if p in vu:
        continue
    bloc, f = [], deque([p]); vu.add(p)
    while f:
        u = f.popleft(); bloc.append(u)
        for v in voisins[u]:
            if v not in vu:
                vu.add(v); f.append(v)
    blocs.append(bloc)
for k, b in enumerate(sorted(blocs, key=len, reverse=True)):
    rem = [noms[i] for i, a, _, s in arcs if s == "R" and a in b]
    print(f"Morceau {k + 1} : {len(b)} points, altitudes {min(pts[p][1] for p in b)}-{max(pts[p][1] for p in b)} m, remontées : {rem}")

pieds = [p for p in pts if pts[p][2] == "PIED_DE_STATION"]
desc, f = set(pieds), deque(pieds)
while f:
    u = f.popleft()
    for v in succ[u]:
        if v not in desc:
            desc.add(v); f.append(v)
print(f"Atteignables depuis les pieds de station : {len(desc)} / {len(pts)}")
print("Non atteignables :", ", ".join(f"{p} {pts[p][0]} ({pts[p][1]} m)" for p in pts if p not in desc))
puits = [p for p in pts if not succ[p]]
print(f"Points sans arc sortant (on ne peut pas en repartir) : {len(puits)} :",
      ", ".join(f"{p} {pts[p][0]} ({pts[p][1]} m)" for p in puits))
