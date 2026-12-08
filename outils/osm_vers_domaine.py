"""Convertit les données OpenStreetMap d'une station (fichier produit par osm_telecharger.py)
en fichier de domaine SnowRide (format v1), en appliquant les hypothèses du projet :
  - sommets = gares de remontées, extrémités et croisements de pistes (Q1) ;
  - une piste est découpée en tronçons à chaque croisement (Q2) et se descend (Q3) ;
  - débit : valeur OSM « aerialway:capacity » si elle existe, sinon débit par défaut du type (parametres.txt) ;
  - durée du trajet : valeur OSM « aerialway:duration » si elle existe, sinon longueur / vitesse type.

Usage : python osm_vers_domaine.py cache.json "Nom du domaine" sortie_domaine.txt sortie_trace.txt
Bibliothèque standard uniquement.
"""
import json
import math
import sys
from collections import defaultdict

RAYON_STATION = 70      # m : une extrémité de piste à moins de 70 m d'une gare est rattachée à cette gare
SEUIL_PIED = 100        # m : départs de remontées à moins de 100 m au-dessus du plus bas = pieds de station (front de neige)
DENIVELE_MIN = 2        # m : en dessous, un tronçon est jugé plat et n'est pas gardé (Q3 : une piste descend)

TYPES = {"chair_lift": "TELESIEGE", "drag_lift": "TELESKI", "t-bar": "TELESKI", "j-bar": "TELESKI",
         "platter": "TELESKI", "rope_tow": "TELESKI", "cable_car": "TELEPHERIQUE", "gondola": "TELECABINE",
         "mixed_lift": "TELECABINE", "magic_carpet": "TAPIS"}
PREFIXE = {"TELESIEGE": "Télésiège", "TELESKI": "Téléski", "TELEPHERIQUE": "Téléphérique",
           "TELECABINE": "Télécabine", "TAPIS": "Tapis"}
VITESSE = {"TAPIS": 0.8, "TELESKI": 3.0, "TELESIEGE": 2.3, "TELECABINE": 5.0, "TELEPHERIQUE": 8.0}  # m/s
NIVEAU = {"novice": "VERT", "easy": "BLEU", "intermediate": "ROUGE", "advanced": "NOIR", "expert": "NOIR"}
SERVICES = {"restaurant": "RESTAURATION", "toilets": "TOILETTES", "first_aid": "POSTE_DE_SECOURS"}


def main():
    cache, nom_domaine, sortie, trace = sys.argv[1:5]
    with open(cache, encoding="utf-8") as f:
        data = json.load(f)
    alt = data["altitudes"]
    lat0 = sum(g["lat"] for w in data["elements"] if w["type"] == "way" for g in w["geometry"][:1]) / \
        max(1, sum(1 for w in data["elements"] if w["type"] == "way"))
    lon0 = sum(g["lon"] for w in data["elements"] if w["type"] == "way" for g in w["geometry"][:1]) / \
        max(1, sum(1 for w in data["elements"] if w["type"] == "way"))
    kx, ky = 111320 * math.cos(math.radians(lat0)), 110540

    def xy(g):
        return ((g["lon"] - lon0) * kx, (g["lat"] - lat0) * ky)

    def z(g):
        return alt[f"{g['lat']:.7f},{g['lon']:.7f}"]

    def dist(a, b):
        return math.hypot(a[0] - b[0], a[1] - b[1])

    remontees, pistes = [], []
    stats = defaultdict(int)
    for w in data["elements"]:
        if w["type"] != "way":
            continue
        t = w["tags"]
        geo = w["geometry"]
        if t.get("aerialway") in TYPES:
            remontees.append(w)
        elif t.get("piste:type") == "downhill":
            ferme = (geo[0]["lat"], geo[0]["lon"]) == (geo[-1]["lat"], geo[-1]["lon"])
            if t.get("area") == "yes" or ferme:
                stats["pistes surfaciques ignorées"] += 1
            elif t.get("piste:difficulty") not in NIVEAU:
                stats["pistes hors niveau ignorées (freeride, sans difficulté)"] += 1
            else:
                pistes.append(w)

    # ---- sommets « clés » : gares des remontées
    gares = []   # (x, y, altitude, nom, est_bas)
    for r in remontees:
        a, b = r["geometry"][0], r["geometry"][-1]
        if z(a) > z(b):
            a, b = b, a
        nom = PREFIXE[TYPES[r["tags"]["aerialway"]]] + " " + r["tags"].get("name", "sans nom")
        r["_bas"], r["_haut"] = a, b
        gares.append([xy(a), z(a), "Bas " + nom])
        gares.append([xy(b), z(b), "Haut " + nom])

    # ---- coupure des pistes : extrémités + sommets partagés par plusieurs tracés (croisements OSM)
    compte = defaultdict(int)
    for w in pistes:
        for g in {(g["lat"], g["lon"]) for g in w["geometry"]}:
            compte[g] += 1
    noeuds = []   # [x, y, altitude, nom, type]

    def noeud(p, h, nom_par_defaut):
        """Rattache un point à un sommet existant proche (gare ou croisement) ou en crée un."""
        for i, n in enumerate(noeuds):
            if dist(p, (n[0], n[1])) <= (RAYON_STATION if n[4] == "GARE" else 8):
                return i
        noeuds.append([p[0], p[1], h, nom_par_defaut, "CROISEMENT"])
        return len(noeuds) - 1

    index_gare = []
    for g in gares:                      # les gares d'abord : elles absorbent les extrémités proches
        i = None
        for k, n in enumerate(noeuds):
            if n[4] == "GARE" and dist(g[0], (n[0], n[1])) <= 25:
                i = k
        if i is None or (len(index_gare) % 2 == 1 and index_gare[-1] == i):   # jamais bas = haut
            noeuds.append([g[0][0], g[0][1], g[1], g[2], "GARE"])
            i = len(noeuds) - 1
        else:
            noeuds[i][3] += " / " + g[2]
        index_gare.append(i)
    for k, r in enumerate(remontees):
        r["_i_bas"], r["_i_haut"] = index_gare[2 * k], index_gare[2 * k + 1]

    troncons = []   # (way, i_origine, i_extremite, longueur, rang)
    for w in pistes:
        geo = w["geometry"]
        coupe = [0] + [k for k in range(1, len(geo) - 1) if compte[(geo[k]["lat"], geo[k]["lon"])] > 1] + [len(geo) - 1]
        for a, b in zip(coupe, coupe[1:]):
            longueur = sum(dist(xy(geo[k]), xy(geo[k + 1])) for k in range(a, b))
            ia = noeud(xy(geo[a]), z(geo[a]), "?")
            ib = noeud(xy(geo[b]), z(geo[b]), "?")
            if ia == ib or longueur < 1:
                stats["tronçons de longueur nulle ignorés"] += 1
                continue
            troncons.append([w, ia, ib, longueur, a])

    # ---- orientation : un tronçon va du sommet le plus haut au plus bas
    gardes = []
    for t in troncons:
        w, ia, ib, l, rang = t
        ha, hb = noeuds[ia][2], noeuds[ib][2]
        if abs(ha - hb) < DENIVELE_MIN:
            stats[f"tronçons plats (< {DENIVELE_MIN} m de dénivelé) ignorés"] += 1
            continue
        if ha < hb:
            t[1], t[2] = ib, ia
            t[4] = -rang                                    # parcouru à l'envers du dessin OSM
        gardes.append(t)

    # ---- regroupement en pistes : une piste = une suite de tronçons consécutifs d'un même tracé OSM
    par_trace = defaultdict(list)
    for t in gardes:
        par_trace[id(t[0])].append(t)
    pistes_sortie = []   # (nom, niveau, [tronçons])
    for lst in par_trace.values():
        lst.sort(key=lambda t: t[4])
        chaine = [lst[0]]
        for t in lst[1:]:
            if t[1] == chaine[-1][2]:
                chaine.append(t)
            else:
                pistes_sortie.append(chaine)
                chaine = [t]
        pistes_sortie.append(chaine)

    # ---- sommets réellement utilisés
    utilises = set()
    for r in remontees:
        utilises |= {r["_i_bas"], r["_i_haut"]}
    for t in gardes:
        utilises |= {t[1], t[2]}

    # ---- liaisons piétonnes (Q4) : un point en cul-de-sac est relié à pied au point utile le plus proche
    sortants, entrants = defaultdict(int), defaultdict(int)
    for r in remontees:
        sortants[r["_i_bas"]] += 1; entrants[r["_i_haut"]] += 1
    for t in gardes:
        sortants[t[1]] += 1; entrants[t[2]] += 1
    pietons = []
    deja = set()

    def relier(i, condition):
        cand = [j for j in utilises if j != i and condition(j)]
        if not cand:
            return
        j = min(cand, key=lambda j: dist((noeuds[i][0], noeuds[i][1]), (noeuds[j][0], noeuds[j][1])))
        d = dist((noeuds[i][0], noeuds[i][1]), (noeuds[j][0], noeuds[j][1]))
        if d <= 300 and frozenset((i, j)) not in deja:
            deja.add(frozenset((i, j)))
            pietons.append((i, j, max(1, round(d))))

    bas_min = min(noeuds[r["_i_bas"]][2] for r in remontees)
    for i in sorted(utilises):
        if sortants[i] == 0:
            relier(i, lambda j: sortants[j] > 0)                 # on ne peut pas repartir de i
        if entrants[i] == 0 and noeuds[i][2] > bas_min + SEUIL_PIED:
            relier(i, lambda j: entrants[j] > 0)                 # on ne peut pas arriver en i
    # ---- tant qu'un point est inaccessible depuis les pieds de station, on le relie à pied
    #      au point accessible le plus proche (300 m au plus)
    pieds_prov = {r["_i_bas"] for r in remontees if noeuds[r["_i_bas"]][2] <= bas_min + SEUIL_PIED}
    while True:
        succ = defaultdict(set)
        for r in remontees:
            succ[r["_i_bas"]].add(r["_i_haut"])
        for t in gardes:
            succ[t[1]].add(t[2])
        for i, j, _ in pietons:
            succ[i].add(j); succ[j].add(i)
        acc, file = set(pieds_prov), list(pieds_prov)
        while file:
            u = file.pop()
            for v in succ[u]:
                if v not in acc:
                    acc.add(v); file.append(v)
        hors = [i for i in utilises if i not in acc]
        if not hors:
            break
        d, i, j = min((dist((noeuds[i][0], noeuds[i][1]), (noeuds[j][0], noeuds[j][1])), i, j)
                      for i in hors for j in acc)
        if d > 300:
            break
        deja.add(frozenset((i, j)))
        pietons.append((j, i, max(1, round(d))))
    stats["liaisons piétonnes ajoutées (300 m au plus)"] = len(pietons)
    stats["points encore inaccessibles depuis le bas"] = len(hors)

    # ---- noms, types, zones
    ordre = sorted(utilises, key=lambda i: -noeuds[i][2])
    ident = {i: f"N{k + 1}" for k, i in enumerate(ordre)}
    bas_remontees = {r["_i_bas"] for r in remontees}
    hmin = min(noeuds[i][2] for i in utilises)
    ncr = 0
    for i in ordre:
        n = noeuds[i]
        if n[4] == "CROISEMENT":
            ncr += 1
            n[3] = f"Croisement {ncr}"
    pieds = {i for i in bas_remontees if noeuds[i][2] <= hmin + SEUIL_PIED}
    plus_haut = ordre[0]

    def zone(h):
        return "Z1" if h < 1400 else ("Z2" if h < 1650 else "Z3")

    def type_point(i):
        if i in pieds:
            return "PIED_DE_STATION"
        if i == plus_haut:
            return "SOMMET"
        return "GARE" if noeuds[i][4] == "GARE" else "CROISEMENT"

    # ---- écriture du fichier de domaine
    L = []
    L.append("# SnowRide - fichier de domaine (format v1, encodage UTF-8)")
    L.append(f"# Jeu D6 : domaine réel « {nom_domaine} », construit automatiquement par outils/osm_vers_domaine.py.")
    L.append("# Sources : © contributeurs OpenStreetMap (licence ODbL) ; altitudes EU-DEM 25 m via OpenTopoData.")
    L.append("# Débits : OSM « aerialway:capacity » quand il existe, sinon champ vide = débit par défaut du type.")
    L.append("# Durées de trajet : OSM « aerialway:duration » quand il existe, sinon estimées (longueur / vitesse type).")
    L.append("")
    L.append(f"DOMAINE;{nom_domaine}")
    L.append("")
    L.append("ZONE;Z1;Front de neige (moins de 1400 m)")
    L.append("ZONE;Z2;Mi-pente (1400 à 1650 m)")
    L.append("ZONE;Z3;Crêtes (plus de 1650 m)")
    L.append("")
    for i in ordre:
        n = noeuds[i]
        L.append(f"POINT;{ident[i]};{n[3]};{round(n[2])};{type_point(i)};{zone(n[2])}")
    L.append("")
    noms_pistes = defaultdict(int)
    lignes_tr = []
    for k, chaine in enumerate(sorted(pistes_sortie, key=lambda c: -noeuds[c[0][1]][2])):
        t0 = chaine[0][0]["tags"]
        nom = t0.get("piste:name") or t0.get("name") or "Sans nom"
        noms_pistes[nom] += 1
        if noms_pistes[nom] > 1:
            nom = f"{nom} ({noms_pistes[nom]})"
        pid = f"P{k + 1}"
        L.append(f"PISTE;{pid};{nom};{NIVEAU[t0['piste:difficulty']]};CLASSIQUE;OUVERTE")
        for j, t in enumerate(chaine):
            lignes_tr.append(f"TRONCON;{pid}T{j + 1};{pid};{ident[t[1]]};{ident[t[2]]};{round(t[3])}")
    L.append("")
    L += lignes_tr
    L.append("")
    nr = 0
    for r in sorted(remontees, key=lambda r: noeuds[r["_i_bas"]][2]):
        nr += 1
        typ = TYPES[r["tags"]["aerialway"]]
        geo = r["geometry"]
        horiz = sum(dist(xy(geo[k]), xy(geo[k + 1])) for k in range(len(geo) - 1))
        dz = noeuds[r["_i_haut"]][2] - noeuds[r["_i_bas"]][2]
        longueur = math.hypot(horiz, dz)
        duree = r["tags"].get("aerialway:duration")
        try:
            duree = float(duree)
        except (TypeError, ValueError):
            duree = longueur / VITESSE[typ] / 60
        debit = r["tags"].get("aerialway:capacity", "").strip()
        if not debit.isdigit():
            debit = ""
        nom = PREFIXE[typ] + " " + r["tags"].get("name", "sans nom")
        r["_id"], r["_nom"] = f"R{nr}", nom
        L.append(f"REMONTEE;R{nr};{nom};{typ};{ident[r['_i_bas']]};{ident[r['_i_haut']]};{round(longueur)};"
                 f"{max(1, round(duree))};{debit};OUVERTE")
    L.append("")
    L.append("# Liaisons piétonnes ajoutées par le convertisseur : point en cul-de-sac relié au point utile le plus proche")
    for k, (i, j, d) in enumerate(pietons):
        L.append(f"PIETON;L{2 * k + 1};L{2 * k + 2};{ident[i]};{ident[j]};{d}")
    L.append("")
    ns = 0
    for e in data["elements"]:
        if e["type"] != "node":
            continue
        t = e.get("tags", {})
        typ = SERVICES.get(t.get("amenity")) or ("POSTE_DE_SECOURS" if t.get("emergency") == "first_aid" else None)
        if not typ:
            continue
        p = xy(e)
        i = min(utilises, key=lambda i: dist(p, (noeuds[i][0], noeuds[i][1])))
        if dist(p, (noeuds[i][0], noeuds[i][1])) > 300:
            continue
        ns += 1
        L.append(f"SERVICE;S{ns};{t.get('name') or typ.replace('_', ' ').capitalize()};{typ};{ident[i]};OUVERT")
    L.append("")
    for k, i in enumerate(sorted(pieds)):
        L.append(f"BORNE;B{k + 1};Borne {noeuds[i][3]};{ident[i]}")
    with open(sortie, "w", encoding="utf-8") as f:
        f.write("\n".join(L) + "\n")

    # ---- tracé pour la carte (coordonnées en mètres)
    T = [f"N;{ident[i]};{noeuds[i][0]:.1f};{noeuds[i][1]:.1f};{round(noeuds[i][2])};{type_point(i)}" for i in ordre]
    for chaine in pistes_sortie:
        niv = NIVEAU[chaine[0][0]["tags"]["piste:difficulty"]]
        for t in chaine:
            geo = t[0]["geometry"]
            T.append(f"P;{niv};" + " ".join(f"{xy(g)[0]:.1f},{xy(g)[1]:.1f}" for g in geo))
            break
    for r in remontees:
        T.append(f"R;{r['_id']};{TYPES[r['tags']['aerialway']]};{r['_nom']};" + " ".join(f"{xy(g)[0]:.1f},{xy(g)[1]:.1f}" for g in r["geometry"]))
    with open(trace, "w", encoding="utf-8") as f:
        f.write("\n".join(T) + "\n")

    print(f"{len(utilises)} points, {len(gardes)} tronçons dans {len(pistes_sortie)} pistes, {nr} remontées, {ns} services")
    print("pieds de station :", ", ".join(f"{ident[i]} {noeuds[i][3]} ({round(noeuds[i][2])} m)" for i in sorted(pieds)))
    for k, v in stats.items():
        print(f"  {k} : {v}")


if __name__ == "__main__":
    main()
