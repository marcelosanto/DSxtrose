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
    # Preserva os testes já distribuídos. Somente o rascunho pode ser atualizado.
    if any(r.get("status") not in ("completed", "draft") for r in current):
        raise RuntimeError("Há um lançamento em andamento ou suspenso na faixa interna.")
    drafts = [r for r in current if r["status"] == "draft"]
    if len(drafts) > 1 or any(len(r.get("versionCodes", [])) != 1 for r in drafts):
        raise RuntimeError("Revise os múltiplos pacotes pendentes na Play Console.")
    digest = hashlib.sha256(data).hexdigest()
    existing = api("GET", edit + "/bundles").get("bundles", [])
    bundle = next((b for b in existing if b.get("sha256", "").lower() == digest), None)
    if bundle is None:
        bundle = api("POST", "/upload" + edit + "/bundles?uploadType=media", data)
    if bundle["sha256"].lower() != digest:
        raise RuntimeError("O SHA-256 recebido difere do AAB local.")
    code = str(bundle["versionCode"])
    previous = [int(v) for r in current for v in r.get("versionCodes", [])]
    if previous and int(code) < max(previous):
        raise RuntimeError("A faixa interna já tem uma versão mais recente.")
    if int(code) in previous:
        api("DELETE", edit)
        print(f"DSxtrose {code} já presente na faixa interna.")
        return
    draft = {"versionCodes": [code], "status": "draft"}
    notes = Path(".github/play/pt-BR.txt")
    if notes.is_file():
        text = notes.read_text(encoding="utf-8").strip()
        if not 1 <= len(text) <= 500:
            raise ValueError("As notas devem ter de 1 a 500 caracteres.")
        draft["releaseNotes"] = [{"language": "pt-BR", "text": text}]
    releases = [r for r in current if r["status"] == "completed"] + [draft]
    result = api("PUT", track, {"track": "internal", "releases": releases})
    if not any(r.get("status") == "draft" and code in r.get("versionCodes", [])
               for r in result.get("releases", [])):
        raise RuntimeError("O Google Play não confirmou o rascunho.")
    api("POST", edit + ":commit")
    print(f"DSxtrose {code} salvo em teste interno como rascunho.")


if __name__ == "__main__":
    upload(Path("dist/DSxtrose-release.aab").read_bytes())
