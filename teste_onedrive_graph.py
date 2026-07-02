#!/usr/bin/env python3
import base64
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

SHARED_URL = "https://icipr-my.sharepoint.com/shared?listurl=https%3A%2F%2Ficipr%2Dmy%2Esharepoint%2Ecom%2Fpersonal%2Flvergani%5Fici%5Ftec%5Fbr%2FDocuments&id=%2Fpersonal%2Flvergani%5Fici%5Ftec%5Fbr%2FDocuments%2FEscala&shareLink=1&ga=1"

OUT_DIR = Path("diagnostico_onedrive_graph")
OUT_DIR.mkdir(exist_ok=True)

LOG = OUT_DIR / "resultado.log"


def log(msg=""):
    print(msg)
    with LOG.open("a", encoding="utf-8") as f:
        f.write(str(msg) + "\n")


def mask_url(url: str) -> str:
    parsed = urllib.parse.urlparse(url)
    return urllib.parse.urlunparse((parsed.scheme, parsed.netloc, parsed.path, "", "QUERY_MASCARADA", ""))


def http_request(url, method="GET", headers=None, body=None, out_file=None, max_preview=1200):
    headers = headers or {}
    req = urllib.request.Request(url, method=method, headers=headers, data=body)

    try:
        with urllib.request.urlopen(req, timeout=30) as resp:
            status = resp.status
            final_url = resp.geturl()
            content_type = resp.headers.get("content-type", "")
            data = resp.read()

            if out_file:
                Path(out_file).write_bytes(data)

            preview = data[:max_preview]
            return {
                "ok": True,
                "status": status,
                "final_url": final_url,
                "content_type": content_type,
                "size": len(data),
                "body": data,
                "preview_text": preview.decode("utf-8", errors="replace"),
            }

    except urllib.error.HTTPError as e:
        body_bytes = e.read()
        return {
            "ok": False,
            "status": e.code,
            "final_url": url,
            "content_type": e.headers.get("content-type", ""),
            "size": len(body_bytes),
            "body": body_bytes,
            "preview_text": body_bytes[:max_preview].decode("utf-8", errors="replace"),
        }
    except Exception as e:
        return {
            "ok": False,
            "status": "EXCEPTION",
            "final_url": url,
            "content_type": "",
            "size": 0,
            "body": b"",
            "preview_text": repr(e),
        }


def share_id_from_url(url: str) -> str:
    encoded = base64.b64encode(url.encode("utf-8")).decode("ascii")
    encoded = encoded.rstrip("=").replace("/", "_").replace("+", "-")
    return "u!" + encoded


def try_parse_json(data: bytes):
    try:
        return json.loads(data.decode("utf-8"))
    except Exception:
        return None


def graph_get(path, token):
    url = "https://graph.microsoft.com/v1.0" + path
    headers = {
        "Authorization": f"Bearer {token}",
        "Accept": "application/json",
    }
    return http_request(url, headers=headers)


def main():
    if LOG.exists():
        LOG.unlink()

    log("== Diagnóstico OneDrive/SharePoint compartilhado ==")
    log("")

    log("1) Teste direto sem autenticação")
    log("URL mascarada: " + mask_url(SHARED_URL))

    direct = http_request(
        SHARED_URL,
        out_file=OUT_DIR / "resposta_direta.bin",
    )

    log(f"HTTP: {direct['status']}")
    log(f"Content-Type: {direct['content_type']}")
    log(f"Tamanho: {direct['size']} bytes")
    log(f"Final URL mascarada: {mask_url(direct['final_url'])}")
    log("")
    log("Prévia da resposta direta:")
    log(direct["preview_text"][:800])
    log("")

    if "text/html" in direct["content_type"].lower():
        log("Interpretação: veio HTML, não veio XLS/XLSX direto.")
    if "login" in direct["preview_text"].lower() or "microsoftonline" in direct["preview_text"].lower():
        log("Interpretação: parece exigir login/cookie Microsoft.")
    log("")

    share_id = share_id_from_url(SHARED_URL)
    log("2) ShareId gerado para Microsoft Graph")
    log(share_id[:80] + "...")  # não precisa logar inteiro
    log("")

    token = os.environ.get("MS_GRAPH_TOKEN", "").strip()

    if not token:
        log("3) MS_GRAPH_TOKEN não definido.")
        log("Sem token, o teste Graph real não pode acessar /shares/{shareId}/driveItem.")
        log("")
        log("Para testar com token, rode assim:")
        log("export MS_GRAPH_TOKEN='2803'")
        log("python3 teste_onedrive_graph.py")
        log("")
        log("Mesmo sem token, o teste direto acima já mostra se o link é download direto ou página autenticada.")
        return

    log("3) Teste Microsoft Graph: /shares/{shareId}/driveItem")
    item = graph_get(f"/shares/{share_id}/driveItem", token)
    log(f"HTTP: {item['status']}")
    log(f"Content-Type: {item['content_type']}")
    log(f"Tamanho: {item['size']} bytes")
    log("Resposta:")
    log(item["preview_text"][:1200])
    log("")

    item_json = try_parse_json(item["body"])
    if not item_json or item["status"] != 200:
        log("Interpretação provável:")
        log("- 401: token inválido/expirado/ausente.")
        log("- 403: falta permissão/scope/admin consent/acesso à pasta.")
        log("- 404: link não resolve para esse usuário/token.")
        return

    name = item_json.get("name")
    item_id = item_json.get("id")
    folder = item_json.get("folder")
    file_facet = item_json.get("file")
    parent_ref = item_json.get("parentReference", {})
    drive_id = parent_ref.get("driveId")

    log(f"DriveItem encontrado: {name}")
    log(f"Tipo: {'pasta' if folder else 'arquivo' if file_facet else 'desconhecido'}")
    log(f"driveId presente: {bool(drive_id)}")
    log(f"itemId presente: {bool(item_id)}")
    log("")

    if folder and drive_id and item_id:
        log("4) Item é pasta. Tentando listar filhos:")
        children = graph_get(f"/drives/{drive_id}/items/{item_id}/children", token)
        log(f"HTTP children: {children['status']}")
        log(f"Resposta children:")
        log(children["preview_text"][:1600])
        log("")

        children_json = try_parse_json(children["body"])
        if not children_json or children["status"] != 200:
            log("Falha ao listar filhos da pasta.")
            return

        values = children_json.get("value", [])
        log("Arquivos encontrados:")
        for v in values:
            log(f"- {v.get('name')} | file={bool(v.get('file'))} | folder={bool(v.get('folder'))} | size={v.get('size')}")

        escala = None
        for v in values:
            n = (v.get("name") or "").lower()
            if n.endswith(".xls") or n.endswith(".xlsx"):
                escala = v
                break

        if not escala:
            log("")
            log("Nenhum .xls/.xlsx encontrado na pasta.")
            return

        escala_id = escala.get("id")
        log("")
        log(f"5) Tentando baixar arquivo de escala: {escala.get('name')}")
        download = http_request(
            f"https://graph.microsoft.com/v1.0/drives/{drive_id}/items/{escala_id}/content",
            headers={"Authorization": f"Bearer {token}"},
            out_file=OUT_DIR / escala.get("name", "escala_baixada.xls"),
        )

        log(f"HTTP download: {download['status']}")
        log(f"Content-Type download: {download['content_type']}")
        log(f"Tamanho download: {download['size']} bytes")

        if download["status"] == 200 and download["size"] > 0:
            log(f"Arquivo salvo em: {OUT_DIR / escala.get('name', 'escala_baixada.xls')}")
        else:
            log("Falha no download do arquivo.")
        return

    if file_facet and drive_id and item_id:
        log("4) Item é arquivo. Tentando baixar conteúdo:")
        download = http_request(
            f"https://graph.microsoft.com/v1.0/drives/{drive_id}/items/{item_id}/content",
            headers={"Authorization": f"Bearer {token}"},
            out_file=OUT_DIR / (name or "arquivo_baixado.xls"),
        )
        log(f"HTTP download: {download['status']}")
        log(f"Content-Type download: {download['content_type']}")
        log(f"Tamanho download: {download['size']} bytes")
        return

    log("Não foi possível determinar pasta/arquivo ou faltou driveId/itemId.")


if __name__ == "__main__":
    main()
