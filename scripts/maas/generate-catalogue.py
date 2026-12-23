#!/usr/bin/env python3
"""Regenerates the catalogue of the Yowyob Location & Maps endpoints (D-236) from its OpenAPI document.

    curl --http1.1 -s https://map.yowyob.com/v3/api-docs -o /tmp/maas.json
    python3 scripts/maas/generate-catalogue.py /tmp/maas.json \
        coreBackend/tnt-link-back-core/src/main/resources/maas/maas-endpoints.json

Who may call what is decided here, not in MAAS: MAAS authorises per Kernel client, so every user of the client could
moderate places or start a data ingestion. The operations below are served to platform
administrators only (permission gofp-admin:manage); the others to any signed-in user.
"""
import json
import sys

ADMIN_PREFIXES = ("/places/moderation", "/moderation", "/geo-data", "/analytics")
ADMIN_OPERATIONS = {
    ("POST", "/places/contributions/{contributionId}/approve"),
    ("POST", "/places/contributions/{contributionId}/reject"),
    ("POST", "/offline/packages"),
    ("POST", "/geofence/zones"),
    ("POST", "/routing/profiles"),
    ("PUT", "/routing/profiles/{profileId}"),
}
PREFIX = "/maas-api/v1"

# Server-side cache of the relay (D-237), only for GET. GLOBAL: data every caller sees the same (tiles, styles, terrain).
# TENANT: data that depends on who asks (a PRIVATE place is shown to its own tenant only), so the tenant is part of the
# key. Everything not listed is never cached: per-person data (history, positions), moderation, analytics, downloads.
CACHE = {
    "/tiles/tilesets/{tileSetId}/{z}/{x}/{y}": ("GLOBAL", 3600),
    "/tiles/terrain-tiles/{z}/{x}/{y}": ("GLOBAL", 3600),
    "/tiles/styles/{themeType}": ("GLOBAL", 600),
    "/tiles/styles/by-name/{name}": ("GLOBAL", 600),
    "/terrain/elevation": ("GLOBAL", 3600),
    "/terrain/slope-aspect": ("GLOBAL", 3600),
    "/places/autocomplete": ("TENANT", 60),
    "/places/search": ("TENANT", 60),
    "/places/nearby": ("TENANT", 60),
    "/places/{ref}": ("TENANT", 300),
    "/places/{ref}/reviews": ("TENANT", 30),
    "/places/{ref}/photos": ("TENANT", 60),
    "/geocode/forward": ("TENANT", 600),
    "/geocode/reverse": ("TENANT", 600),
    "/safety-zones": ("TENANT", 300),
    "/safety-zones/{zoneId}": ("TENANT", 300),
    "/safety-zones/{zoneId}/sources": ("TENANT", 300),
    "/traffic/status": ("TENANT", 30),
    "/traffic/segments": ("TENANT", 30),
    "/traffic/incidents": ("TENANT", 30),
    "/geofence/zones": ("TENANT", 120),
    "/offline/packages": ("TENANT", 60),
    "/routing/profiles/default": ("TENANT", 600),
    "/indoor/layout/{buildingId}": ("TENANT", 600),
}


def main(src, dst):
    spec = json.load(open(src))
    out = []
    for full, ops in sorted(spec["paths"].items()):
        path = full[len(PREFIX):]
        for method, op in sorted(ops.items()):
            method = method.upper()
            query = [p["name"] for p in op.get("parameters", []) if p.get("in") == "query"]
            body = op.get("requestBody", {}).get("content", {})
            responses = op.get("responses", {})
            ok = next((r for c, r in responses.items() if c.startswith("2")), {})
            ctypes = list(ok.get("content", {}).keys())
            admin = path.startswith(ADMIN_PREFIXES) or (method, path) in ADMIN_OPERATIONS
            scope, ttl = CACHE.get(path, ("NONE", 0)) if method == "GET" and not admin else ("NONE", 0)
            out.append({
                "id": f"{method} {path}",
                "method": method,
                "path": path,
                "tag": (op.get("tags") or ["other"])[0],
                "scope": "ADMIN" if admin else "USER",
                "query": query,
                "body": bool(body),
                "multipart": any(c.startswith("multipart/") for c in body),
                "binary": bool(ctypes) and not any("json" in c or c == "*/*" for c in ctypes),
                "cacheScope": scope,
                "cacheTtlSeconds": ttl,
            })
    json.dump({"source": "https://map.yowyob.com/v3/api-docs", "operations": out}, open(dst, "w"), indent=1, ensure_ascii=False)
    print(len(out), "operations,", sum(o["scope"] == "ADMIN" for o in out), "admin")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
