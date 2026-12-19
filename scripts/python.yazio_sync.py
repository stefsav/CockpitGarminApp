import os
from datetime import date, timedelta
import requests

YAZIO_BASE = "https://yzapi.yazio.com/v22"
CLIENT_ID = "3_5rbw4kehpugw8ogsc8ck8oo4ogswgckcskc04gcg8kk8k48ssw"
CLIENT_SECRET = "25gdtt1hvdi8gwowoww4oo88sgsw0oo04o0og0kkgwwks8k0k"
USER_AGENT = "YAZIO/26.30.1 (com.yazio.ios.YAZIO; build:2607271240; iOS 27.0.0) Ktor"

YAZIO_EMAIL = os.environ["YAZIO_EMAIL"]
YAZIO_PASSWORD = os.environ["YAZIO_PASSWORD"]
APPS_SCRIPT_EXEC_URL = os.environ["APPS_SCRIPT_EXEC_URL"]

MEAL_MAP = {
    "breakfast": "Pdej",
    "lunch": "Dej",
    "snack": "Encas",
    "dinner": "Diner",
}


def get_token():
    resp = requests.post(
        f"{YAZIO_BASE}/oauth/token",
        headers={"User-Agent": USER_AGENT},
        data={
            "client_id": CLIENT_ID,
            "client_secret": CLIENT_SECRET,
            "grant_type": "password",
            "username": YAZIO_EMAIL,
            "password": YAZIO_PASSWORD,
        },
        timeout=30,
    )
    resp.raise_for_status()
    return resp.json()["access_token"]


def extraire_nutrition_jour(token, date_str):
    resp = requests.get(
        f"{YAZIO_BASE}/user/widgets/daily-summary",
        headers={
            "Authorization": f"Bearer {token}",
            "User-Agent": USER_AGENT,
        },
        params={"date": date_str},
        timeout=30,
    )
    resp.raise_for_status()
    data = resp.json() or {}
    meals = data.get("meals") or {}

    ligne = {"Date": date_str}
    tot_kcal = tot_g = tot_p = tot_l = 0.0
    a_des_donnees = False

    for api_key, prefix in MEAL_MAP.items():
        meal = meals.get(api_key) or {}
        nut = meal.get("nutrients") or {}
        kcal = float(nut.get("energy.energy") or 0)
        g = float(nut.get("nutrient.carb") or 0)
        p = float(nut.get("nutrient.protein") or 0)
        l = float(nut.get("nutrient.fat") or 0)

        if kcal > 0 or g > 0 or p > 0 or l > 0:
            a_des_donnees = True
            ligne[f"{prefix}_kcal"] = round(kcal)
            ligne[f"{prefix}_G"] = round(g, 1)
            ligne[f"{prefix}_P"] = round(p, 1)
            ligne[f"{prefix}_L"] = round(l, 1)
            tot_kcal += kcal
            tot_g += g
            tot_p += p
            tot_l += l

    if not a_des_donnees:
        return None

    ligne["Calories_kcal"] = round(tot_kcal)
    ligne["Glucides_g"] = round(tot_g, 1)
    ligne["Proteines_g"] = round(tot_p, 1)
    ligne["Lipides_g"] = round(tot_l, 1)
    return ligne


def main():
    token = get_token()
    lignes = []
    # Récupère les 3 derniers jours (J-2, hier, aujourd'hui)
    for delta in (2, 1, 0):
        d_str = (date.today() - timedelta(days=delta)).isoformat()
        try:
            ligne = extraire_nutrition_jour(token, d_str)
            if ligne:
                lignes.append(ligne)
                print(f"Yazio {d_str} : {ligne['Calories_kcal']} kcal")
            else:
                print(f"Yazio {d_str} : aucune donnée")
        except Exception as e:
            print(f"Erreur Yazio ({d_str}): {e}")

    if not lignes:
        print("Aucune ligne nutrition à envoyer.")
        return

    resp = requests.post(
        APPS_SCRIPT_EXEC_URL,
        json={"nutrition": lignes},
        timeout=60,
    )
    print("Statut HTTP:", resp.status_code)
    print("Réponse:", resp.text)


if __name__ == "__main__":
    main()
