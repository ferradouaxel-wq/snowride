"""Télécharge depuis OpenStreetMap (API Overpass) les remontées, pistes et services d'une zone,
puis l'altitude de chaque sommet des tracés (API publique OpenTopoData, modèle EU-DEM 25 m).

Usage : python osm_telecharger.py <sud> <ouest> <nord> <est> <fichier_sortie.json>
Bibliothèque standard uniquement. Les résultats sont mis en cache dans le fichier de sortie.
"""
import json
import sys
import time
import urllib.parse
import urllib.request

UA = {"User-Agent": "SnowRide-projet-etudiant/1.0", "Accept": "application/json"}


def overpass(bbox):
    s, o, n, e = bbox
    q = f"""[out:json][timeout:90];
(
  way["aerialway"]({s},{o},{n},{e});
  way["piste:type"="downhill"]({s},{o},{n},{e});
  node["amenity"~"restaurant|toilets|first_aid|shelter"]({s},{o},{n},{e});
  node["emergency"="first_aid"]({s},{o},{n},{e});
);
out geom;"""
    serveurs = ["https://overpass-api.de/api/interpreter", "https://overpass.kumi.systems/api/interpreter",
                "https://overpass.private.coffee/api/interpreter"]
    for essai in range(6):
        url = serveurs[essai % len(serveurs)]
        try:
            req = urllib.request.Request(url, data=urllib.parse.urlencode({"data": q}).encode(), headers=UA)
            with urllib.request.urlopen(req, timeout=150) as r:
                return json.loads(r.read().decode("utf-8"))
        except Exception as ex:  # serveur saturé : on change de serveur et on réessaie
            print(f"  {url} : {ex} ; nouvel essai")
            time.sleep(5)
    raise RuntimeError("Overpass indisponible")


def altitudes(points):
    """points : liste de (lat, lon) -> liste d'altitudes (m). Lots de 100, une requête par seconde."""
    res = []
    for i in range(0, len(points), 100):
        lot = points[i:i + 100]
        loc = "|".join(f"{la:.6f},{lo:.6f}" for la, lo in lot)
        url = "https://api.opentopodata.org/v1/eudem25m?locations=" + urllib.parse.quote(loc, safe=",|.")
        for essai in range(4):
            try:
                with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=60) as r:
                    d = json.loads(r.read().decode("utf-8"))
                break
            except Exception as ex:  # le service limite le débit : on réessaie
                print("  nouvel essai altitude :", ex)
                time.sleep(2 + 2 * essai)
        else:
            raise RuntimeError("altitudes indisponibles")
        res += [x["elevation"] for x in d["results"]]
        time.sleep(1.1)
    return res


def main():
    s, o, n, e = map(float, sys.argv[1:5])
    sortie = sys.argv[5]
    print("Overpass...")
    data = overpass((s, o, n, e))
    ways = [w for w in data["elements"] if w["type"] == "way"]
    print(f"  {len(ways)} tracés, {len(data['elements']) - len(ways)} services")
    pts = sorted({(g["lat"], g["lon"]) for w in ways for g in w["geometry"]})
    print(f"Altitudes de {len(pts)} sommets de tracés...")
    alt = altitudes(pts)
    data["altitudes"] = {f"{la:.7f},{lo:.7f}": a for (la, lo), a in zip(pts, alt)}
    with open(sortie, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False)
    print("écrit :", sortie)


if __name__ == "__main__":
    main()
