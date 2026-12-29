#!/usr/bin/env python3
"""Download breed photos only when their Commons metadata confirms a reusable free licence.

Accepted: Public Domain/CC0, CC BY and CC BY-SA. NC/ND and unknown licences are rejected.
Every selected file is recorded in app/src/main/assets/breed_photo_credits.txt.
"""
import os, re, json, time, html, urllib.parse, urllib.request, urllib.error

API = "https://commons.wikimedia.org/w/api.php"
OUT = "app/src/main/res/drawable-nodpi"
ASSETS = "app/src/main/assets"
os.makedirs(OUT, exist_ok=True)
os.makedirs(ASSETS, exist_ok=True)

BREEDS={
"breed_european":"Category:Studio portrait photographs of domestic short-haired cats",
"breed_maine_coon":"Category:Studio portrait photographs of Maine Coon cats",
"breed_british":"Category:Studio portrait photographs of British Shorthair cats",
"breed_ragdoll":"Category:Studio portrait photographs of Ragdoll cats",
"breed_siamese":"Category:Studio portrait photographs of Siamese cats",
"breed_persian":"Category:Studio portrait photographs of Persian cats",
"breed_norwegian":"Category:Studio portrait photographs of Norwegian Forest Cats",
"breed_sphynx":"Category:Studio portrait photographs of Sphynx cats",
"breed_bengal":"Category:Studio portrait photographs of Bengal cats",
"breed_abyssinian":"Category:Studio portrait photographs of Abyssinian cats",
"breed_european_longhair":"Category:European longhair cats",
"breed_british_longhair":"Category:British Longhair cats",
"breed_scottish_fold":"Category:Scottish Fold cats",
"breed_scottish_straight":"Category:Scottish Straight cats",
"breed_russian_blue":"Category:Russian Blue cats",
"breed_siberian":"Category:Siberian cats",
"breed_birman":"Category:Birman cats",
"breed_burmese":"Category:Burmese cats",
"breed_oriental":"Category:Oriental Shorthair cats",
"breed_balinese":"Category:Balinese cats",
"breed_somali":"Category:Somali cats",
"breed_korat":"Category:Korat cats",
"breed_singapura":"Category:Singapura cats",
"breed_devon_rex":"Category:Devon Rex cats",
"breed_cornish_rex":"Category:Cornish Rex cats",
"breed_american_shorthair":"Category:American Shorthair cats",
"breed_american_wirehair":"Category:American Wirehair cats",
"breed_egyptian_mau":"Category:Egyptian Mau cats",
"breed_ocicat":"Category:Ocicat cats",
"breed_savannah":"Category:Savannah cats",
"breed_chausie":"Category:Chausie cats",
"breed_manx":"Category:Manx cats",
"breed_japanese_bobtail":"Category:Japanese Bobtail cats",
"breed_american_bobtail":"Category:American Bobtail cats",
"breed_turkish_van":"Category:Turkish Van cats",
"breed_turkish_angora":"Category:Turkish Angora cats",
"breed_chartreux":"Category:Chartreux cats",
"breed_havana_brown":"Category:Havana Brown cats",
"breed_tonkinese":"Category:Tonkinese cats",
"breed_snowshoe":"Category:Snowshoe cats",
"breed_laperm":"Category:LaPerm cats",
"breed_selkirk_rex":"Category:Selkirk Rex cats",
"breed_peterbald":"Category:Peterbald cats",
"breed_donskoy":"Category:Donskoy cats",
"breed_lykoi":"Category:Lykoi cats",
"breed_neva_masquerade":"Category:Neva Masquerade cats",
"breed_bambino":"Category:Bambino cats",
"breed_toyger":"Category:Toyger cats"}

def fetch(url, timeout=60):
    req = urllib.request.Request(url, headers={
        "User-Agent": "KociSwiatAndroid/1.0 (https://github.com/tomas9009/Koci-swiat; image attribution in app)"
    })
    with urllib.request.urlopen(req, timeout=timeout) as response:
        return response.read()

def api(params):
    params.update(format="json", maxlag="5")
    url = API + "?" + urllib.parse.urlencode(params)
    return json.loads(fetch(url).decode("utf-8"))

def plain(value):
    return html.unescape(re.sub(r"<[^>]+>", "", value or "")).strip()

def accepted_license(meta):
    short = plain(meta.get("LicenseShortName", {}).get("value", "")).lower()
    # Do not assume a licence when Commons metadata is missing.
    if short in {"cc0", "cc0 1.0", "public domain", "public domain mark", "pd"}:
        return True
    # Allow attribution and attribution-sharealike only; explicitly exclude NC/ND.
    if "nc" in short or "nd" in short or "gfdl" in short:
        return False
    return bool(re.fullmatch(r"cc by(?:-sa)?(?: [1234]\.0(?:-[a-z-]+)?)?", short))

def candidates(category):
    data = api({
        "action": "query", "generator": "categorymembers",
        "gcmtitle": category, "gcmtype": "file", "gcmlimit": "100",
        "prop": "imageinfo", "iiprop": "url|size|extmetadata",
        "iiurlwidth": "1400"
    })
    found = []
    for page in data.get("query", {}).get("pages", {}).values():
        info = (page.get("imageinfo") or [{}])[0]
        title = page.get("title", "")
        meta = info.get("extmetadata", {})
        if (info.get("thumburl") and re.search(r"\.(jpg|jpeg|png)$", title, re.I)
                and info.get("width", 0) >= 700 and info.get("height", 0) >= 500
                and accepted_license(meta)):
            found.append((info.get("width", 0) * info.get("height", 0), title, info))
    return sorted(found, reverse=True, key=lambda item: item[0])

def search_fallback(category):
    term = category.replace("Category:Studio portrait photographs of ", "")
    term = term.replace("Category:", "").replace(" cats", " cat")
    data = api({
        "action": "query", "generator": "search",
        "gsrsearch": term + " cat breed", "gsrnamespace": "6",
        "gsrlimit": "50", "prop": "imageinfo",
        "iiprop": "url|size|extmetadata", "iiurlwidth": "1400"
    })
    found = []
    for page in data.get("query", {}).get("pages", {}).values():
        info = (page.get("imageinfo") or [{}])[0]
        title = page.get("title", "")
        meta = info.get("extmetadata", {})
        if (info.get("thumburl") and re.search(r"\.(jpg|jpeg|png)$", title, re.I)
                and info.get("width", 0) >= 700 and info.get("height", 0) >= 500
                and accepted_license(meta)):
            found.append((info.get("width", 0) * info.get("height", 0), title, info))
    return sorted(found, reverse=True, key=lambda item: item[0])

credits = [
    "ŹRÓDŁA I LICENCJE ZDJĘĆ RAS KOTÓW",
    "Wszystkie zdjęcia poniżej pobrano z Wikimedia Commons. Wybrano wyłącznie pliki oznaczone jako domena publiczna/CC0, CC BY lub CC BY-SA.",
    "Każdy plik ma podane źródło, autora i licencję. Warunki licencji należy zachować przy dalszym udostępnianiu.",
    ""
]
used = set()
missing = []

for image_name, category in BREEDS.items():
    print("Szukam wolnego zdjęcia:", image_name, flush=True)
    options = candidates(category)
    if not options:
        options = search_fallback(category)
    selected = next((item for item in options if item[1] not in used), None)
    if not selected:
        missing.append(image_name)
        print("BRAK zdjęcia z potwierdzoną licencją:", image_name, flush=True)
        continue

    _, title, info = selected
    meta = info.get("extmetadata", {})
    thumb = info["thumburl"]
    raw = fetch(thumb, timeout=90)
    if len(raw) < 20000:
        raise RuntimeError("Pobrany plik jest niekompletny: " + title)
    with open(os.path.join(OUT, image_name + ".jpg"), "wb") as target:
        target.write(raw)

    used.add(title)
    author = plain(meta.get("Artist", {}).get("value", "")) or "Autor niepodany w metadanych"
    license_name = plain(meta.get("LicenseShortName", {}).get("value", ""))
    license_url = plain(meta.get("LicenseUrl", {}).get("value", ""))
    file_url = "https://commons.wikimedia.org/wiki/" + urllib.parse.quote(title.replace(" ", "_"))
    credits.extend([
        image_name,
        "Plik: " + title,
        "Autor: " + author,
        "Licencja: " + license_name,
        "Treść licencji: " + (license_url or "sprawdź stronę pliku"),
        "Źródło: " + file_url,
        ""
    ])
    print("Pobrano:", image_name, "—", license_name, flush=True)
    time.sleep(1.0)

with open(os.path.join(ASSETS, "breed_photo_credits.txt"), "w", encoding="utf-8") as target:
    target.write("\n".join(credits))

if missing:
    credits.extend([
        "RASY BEZ ZDJĘCIA",
        "Dla poniższych ras nie znaleziono w tym przebiegu zdjęcia z potwierdzoną wolną licencją. Aplikacja pokaże neutralny placeholder zamiast zdjęcia o nieznanych prawach:",
        ", ".join(missing),
        ""
    ])
    with open(os.path.join(ASSETS, "breed_photo_credits.txt"), "w", encoding="utf-8") as target:
        target.write("\\n".join(credits))
print("Gotowe. Zdjęcia z potwierdzoną wolną licencją:", len(used), "Brak zdjęcia:", len(missing), flush=True)
