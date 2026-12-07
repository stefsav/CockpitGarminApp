import json
import os
from garminconnect import Garmin

def get_garmin_client() -> Garmin:
    token_json = os.environ.get("GARMIN_TOKEN", "").strip()
    token_dir = os.environ.get("GARMIN_TOKEN_DIR", ".garmin_tokens")

    if token_json:
        os.makedirs(token_dir, exist_ok=True)
        parsed = json.loads(token_json)
        # Si le JSON contient les clés à plat (di_token, etc.)
        if "di_token" in parsed or "oauth1_token" in parsed:
            with open(os.path.join(token_dir, "oauth2_token.json"), "w", encoding="utf-8") as f:
                json.dump(parsed, f)
        else:
            # Si le JSON regroupe plusieurs fichiers {nom_fichier: contenu}
            for fname, content in parsed.items():
                target = fname if fname.endswith(".json") else f"{fname}.json"
                with open(os.path.join(token_dir, target), "w", encoding="utf-8") as f:
                    if isinstance(content, str):
                        f.write(content)
                    else:
                        json.dump(content, f)

        client = Garmin()
        client.login(token_dir)
        return client

    email = os.environ.get("GARMIN_EMAIL", "")
    password = os.environ.get("GARMIN_PASSWORD", "")
    client = Garmin(email, password)
    try:
        client.login(token_dir)
    except TypeError:
        client.login()
    return client
