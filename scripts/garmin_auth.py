import json
import os
from garminconnect import Garmin


def get_garmin_client() -> Garmin:
    token_json = (
        os.environ.get("GARMIN_DI_TOKEN_JSON", "").strip()
        or os.environ.get("GARMIN_TOKEN", "").strip()
    )
    token_dir = os.environ.get("GARMIN_TOKEN_DIR", ".garmin_tokens")

    if not token_json:
        raise RuntimeError(
            "Secret GARMIN_DI_TOKEN_JSON (ou GARMIN_TOKEN) manquant ou vide."
        )

    os.makedirs(token_dir, exist_ok=True)
    parsed = json.loads(token_json)
    if not isinstance(parsed, dict):
        raise RuntimeError("Le token Garmin doit être un objet JSON.")

    for fname, content in parsed.items():
        target = fname if fname.endswith(".json") else f"{fname}.json"
        with open(os.path.join(token_dir, target), "w", encoding="utf-8") as f:
            if isinstance(content, str):
                f.write(content)
            else:
                json.dump(content, f)

    di_path = os.path.join(token_dir, "garmin_tokens.json")
    if "di_token" in parsed and not os.path.exists(di_path):
        with open(di_path, "w", encoding="utf-8") as f:
            json.dump(parsed, f)

    client = Garmin()
    client.login(token_dir)
    return client
