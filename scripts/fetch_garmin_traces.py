import json
import os
from datetime import datetime, timezone
from garminconnect import Garmin


def get_garmin_client() -> Garmin:
    token_json = os.environ.get("GARMIN_TOKEN", "").strip()
    token_dir = os.environ.get("GARMIN_TOKEN_DIR", ".garmin_tokens")
    email = os.environ.get("GARMIN_EMAIL", "").strip()
    password = os.environ.get("GARMIN_PASSWORD", "").strip()

    has_valid_tokens = False
    if token_json:
        os.makedirs(token_dir, exist_ok=True)
        parsed = json.loads(token_json)
        if isinstance(parsed, dict):
            # Cas 1 : bundle {"garmin_tokens.json": "{\"di_token\":...}"} ou {"oauth1_token.json": ...}
            for fname, content in parsed.items():
                target = fname if fname.endswith(".json") else f"{fname}.json"
                with open(os.path.join(token_dir, target), "w", encoding="utf-8") as f:
                    if isinstance(content, str):
                        f.write(content)
                    else:
                        json.dump(content, f)

            # Cas 2 : JSON direct {"di_token": "..."}
            if "di_token" in parsed and not os.path.exists(os.path.join(token_dir, "garmin_tokens.json")):
                with open(os.path.join(token_dir, "garmin_tokens.json"), "w", encoding="utf-8") as f:
                    json.dump(parsed, f)

            has_valid_tokens = (
                os.path.exists(os.path.join(token_dir, "garmin_tokens.json"))
                or (
                    os.path.exists(os.path.join(token_dir, "oauth1_token.json"))
                    and os.path.exists(os.path.join(token_dir, "oauth2_token.json"))
                )
            )

    if has_valid_tokens:
        client = Garmin()
        client.login(token_dir)
        return client

    if email and password:
        client = Garmin(email, password)
        try:
            client.login(token_dir)
        except TypeError:
            client.login()
        return client

    raise RuntimeError(
        "Aucun token valide dans GARMIN_TOKEN et GARMIN_EMAIL/GARMIN_PASSWORD absents."
    )


def classify_discipline(activity: dict) -> str | None:
    type_key = (
        (activity.get("activityType") or {}).get("typeKey")
        or ""
    ).lower()
    if "running" in type_key or "trail" in type_key:
        return "course"
    if "cycling" in type_key or "bike" in type_key or "biking" in type_key:
        return "velo"
    if "hiking" in type_key or "walking" in type_key:
        return "randonnee"
    return None


def extract_points(activity_id: int | str, client: Garmin) -> list[dict]:
    points: list[dict] = []
    try:
        details = client.get_activity_details(activity_id) or {}
        geo = details.get("geoPolylineDTO") or {}
        metrics = geo.get("polyline") or []
        for p in metrics:
            lat = p.get("lat")
            lon = p.get("lon")
            if lat is not None and lon is not None:
                points.append({"lat": float(lat), "lon": float(lon)})
    except Exception as exc:
        print(f"[WARN] Impossible d'extraire la trace pour activityId={activity_id}: {exc}")
    return points


def main() -> None:
    client = get_garmin_client()
    activities = client.get_activities(0, 25) or []

    # Tri décroissant par date de début pour privilégier la séance la plus récente
    activities_sorted = sorted(
        activities,
        key=lambda a: str(a.get("startTimeLocal") or a.get("startTimeGMT") or ""),
        reverse=True,
    )

    traces: dict[str, dict] = {}
    for act in activities_sorted:
        discipline = classify_discipline(act)
        if not discipline or discipline in traces:
            continue

        activity_id = act.get("activityId")
        if activity_id is None:
            continue

        start_time = str(act.get("startTimeLocal") or act.get("startTimeGMT") or "")
        act_name = act.get("activityName") or discipline
        points = extract_points(activity_id, client)

        if len(points) >= 2:
            traces[discipline] = {
                "activityId": str(activity_id),
                "name": act_name,
                "startTimeLocal": start_time,
                "points": points,
            }
            print(f"[OK] {discipline}: id={activity_id} | {start_time} | {act_name} ({len(points)} pts)")
        else:
            print(f"[SKIP] {discipline}: id={activity_id} | {start_time} | {act_name} (0 ou 1 pt GPS)")

        if len(traces) == 3:
            break

    payload = {
        "generatedAt": datetime.now(timezone.utc).isoformat(),
        "traces": traces,
    }

    with open("garmin_traces.json", "w", encoding="utf-8") as f:
        json.dump(payload, f, ensure_ascii=False, indent=2)


if __name__ == "__main__":
    main()
