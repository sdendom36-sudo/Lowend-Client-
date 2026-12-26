#!/usr/bin/env python3
"""Download the newest 1.21.4 Fabric release of each mod (plus required dependencies) from Modrinth."""
import hashlib, json, pathlib, sys, urllib.parse, urllib.request

API = "https://api.modrinth.com/v2"
MODS = ["fabric-api", "sodium", "lithium", "ferrite-core", "immediatelyfast", "entityculling", "dynamic-fps"]

def get(url):
    request = urllib.request.Request(url, headers={"User-Agent": "lowend-client/0.1"})
    with urllib.request.urlopen(request, timeout=60) as response:
        return response.read()

def newest(project, fetch=get):
    query = urllib.parse.urlencode({"loaders": '["fabric"]', "game_versions": '["1.21.4"]'})
    versions = json.loads(fetch(f"{API}/project/{project}/version?{query}"))
    releases = [v for v in versions if v["version_type"] == "release"]
    if not releases:
        raise RuntimeError(f"no 1.21.4 Fabric release for {project}")
    return max(releases, key=lambda v: v["date_published"])

def install(target, mods=MODS, fetch=get):
    target.mkdir(parents=True, exist_ok=True)
    queue, seen = list(mods), set()
    while queue:
        version = newest(queue.pop(0), fetch)
        if version["project_id"] in seen:
            continue
        seen.add(version["project_id"])
        file = next((f for f in version["files"] if f["primary"]), version["files"][0])
        data = fetch(file["url"])
        if hashlib.sha512(data).hexdigest() != file["hashes"]["sha512"]:
            raise RuntimeError(f"checksum mismatch: {file['filename']}")
        (target / pathlib.Path(file["filename"]).name).write_bytes(data)
        print("OK", file["filename"])
        queue += [d["project_id"] for d in version["dependencies"]
                  if d["dependency_type"] == "required" and d["project_id"]]

if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit("usage: fetch_mods.py <empty mods folder>")
    install(pathlib.Path(sys.argv[1]))
