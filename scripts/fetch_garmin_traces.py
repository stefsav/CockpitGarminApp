import json
from datetime import datetime, timezone
from pathlib import Path
from garminconnect import Garmin

from garmin_auth import get_garmin_client

OUTPUT_PATH = Path("data/garmin_traces.json")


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

    OUTPUT_PATH.parent.mkdir(parents=True, exist_ok=True)
    payload = {
        "generatedAt": datetime.now(timezone.utc).isoformat(),
        "traces": traces,
    }

    OUTPUT_PATH.write_text(
        json.dumps(payload, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )


if __name__ == "__main__":
    main()
