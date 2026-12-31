"""Envia apenas o AAB do DSxtrose e mantém a versão em rascunho."""
import hashlib
import json
import os
from pathlib import Path
from urllib.error import HTTPError
from urllib.request import Request, urlopen

HOST = "https://androidpublisher.googleapis.com"
ROOT = "/androidpublisher/v3/applications/com.capixabaapps.dsxtrose/edits"


def api(method, path, body=None):
    binary = isinstance(body, bytes)
    data = body if binary or body is None else json.dumps(body).encode()
    headers = {
        "Authorization": "Bearer " + os.environ["PLAY_TOKEN"],
        "Content-Type": "application/octet-stream" if binary else "application/json",
    }
    request = Request(HOST + path, data=data, headers=headers, method=method)
    try:
        with urlopen(request, timeout=300) as response:
            return json.loads(response.read() or b"{}")
    except HTTPError as error:
        detail = json.loads(error.read()).get("error", {}).get("message", error.reason)
        raise RuntimeError(f"Google Play HTTP {error.code}: {detail}") from None


def upload(data):
    edit = ROOT + "/" + api("POST", ROOT, {})["id"]
    track = edit + "/tracks/internal"
    current = api("GET", track).get("releases", [])
    if any(item.get("status") != "completed" for item in current):
        raise RuntimeError("Há uma versão interna pendente. Resolva-a na Play Console antes de enviar outra.")
    bundle = api("POST", "/upload" + edit + "/bundles?uploadType=media", data)
    if bundle["sha256"].lower() != hashlib.sha256(data).hexdigest():
        raise RuntimeError("O SHA-256 recebido difere do AAB local.")
    code = str(bundle["versionCode"])
    draft = {"versionCodes": [code], "status": "draft"}
    result = api("PUT", track, {"track": "internal", "releases": current + [draft]})
    if not any(r.get("status") == "draft" and code in r.get("versionCodes", [])
               for r in result.get("releases", [])):
        raise RuntimeError("O Google Play não confirmou o rascunho.")
    api("POST", edit + ":commit")
    print(f"DSxtrose {code} salvo em teste interno como rascunho.")


if __name__ == "__main__":
    upload(Path("dist/DSxtrose-release.aab").read_bytes())
