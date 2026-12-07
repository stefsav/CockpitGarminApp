import json
import os
import xml.etree.ElementTree as ET
from datetime import datetime
from typing import Any, Dict, List, Optional
from garminconnect import Garmin

TARGET_DISCIPLINES = {
    "course": {"running", "trail_running", "track_running", "street_running"},
    "velo": {"cycling", "road_biking", "mountain_biking", "gravel_cycling", "indoor_cycling"},
    "randonnee": {"hiking", "walking"},
}


def get_garmin_client() -> Garmin:
    email = os.environ.get("GARMIN_EMAIL", "")
    password = os.environ.get("GARMIN_PASSWORD", "")
    token_dir = os.environ.get("GARMIN_TOKEN_DIR", ".garmin_tokens")

    client = Garmin(email, password)
    try:
        client.login(token_dir)
    except TypeError:
        client.login()
    return client


def parse_gpx_points(gpx_xml: str, keep_every: int = 5) -> List[Dict[str, float]]:
    if not gpx_xml:
        return []
    root = ET.fromstring(gpx_xml)
    points: List[Dict[str, float]] = []
    idx = 0
    for elem in root.iter():
        if elem.tag.endswith("trkpt"):
            lat = elem.attrib.get("lat")
            lon = elem.attrib.get("lon")
            if lat is not None and lon is not None:
                if idx % max(1, keep_every) == 0:
                    points.append({
                        "lat": round(float(lat), 6),
                        "lon": round(float(lon), 6),
                    })
                idx += 1
    return points


def activity_type_key(activity: Dict[str, Any]) -> str:
    act_type = activity.get("activityType") or {}
    return str(act_type.get("typeKey", "")).lower()


def find_latest_activity(
    activities: List[Dict[str, Any]],
    allowed_keys: set[str],
) -> Optional[Dict[str, Any]]:
    for act in activities:
        if activity_type_key(act) in allowed_keys:
            return act
    return None


def fetch_discipline_traces(limit: int = 50, keep_every: int = 5) -> Dict[str, Any]:
    client = get_garmin_client()
    activities = client.get_activities(0, limit)

    result: Dict[str, Any] = {
        "generatedAt": datetime.utcnow().isoformat() + "Z",
        "traces": {},
    }

    for group_name, keys in TARGET_DISCIPLINES.items():
        latest = find_latest_activity(activities, keys)
        if not latest:
            result["traces"][group_name] = None
            continue

        activity_id = latest.get("activityId")
        gpx_bytes = client.download_activity(
            activity_id,
            dl_fmt=client.ActivityDownloadFormat.GPX,
        )
        gpx_text = gpx_bytes.decode("utf-8", errors="ignore") if isinstance(gpx_bytes, (bytes, bytearray)) else str(gpx_bytes)
        points = parse_gpx_points(gpx_text, keep_every=keep_every)

        result["traces"][group_name] = {
            "activityId": activity_id,
            "name": latest.get("activityName", ""),
            "startTimeLocal": latest.get("startTimeLocal", ""),
            "typeKey": activity_type_key(latest),
            "distanceKm": round(float(latest.get("distance", 0.0)) / 1000.0, 2),
            "elevationGainM": round(float(latest.get("elevationGain", 0.0))),
            "pointCount": len(points),
            "points": points,
        }

    return result


if __name__ == "__main__":
    data = fetch_discipline_traces(limit=60, keep_every=5)
    with open("garmin_traces.json", "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
    print("Export terminé -> garmin_traces.json")
