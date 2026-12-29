import os,re,json,time,html,urllib.parse,urllib.request,urllib.error
API="https://commons.wikimedia.org/w/api.php"
OUT="app/src/main/res/drawable-nodpi"; ASSETS="app/src/main/assets"
os.makedirs(OUT,exist_ok=True); os.makedirs(ASSETS,exist_ok=True)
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
 last_error = None
 for attempt in range(2):
  try:
   req = urllib.request.Request(url, headers={"User-Agent":"KociSwiatAndroid/1.0 (https://github.com/tomas9009/Koci-swiat; breed photo attribution included)"})
   with urllib.request.urlopen(req, timeout=timeout) as response:
    return response.read()
  except (urllib.error.HTTPError, urllib.error.URLError, TimeoutError) as error:
   last_error = error
   retry_after = getattr(error, "headers", {}).get("Retry-After") if getattr(error, "headers", None) else None
   delay = max(10, int(retry_after)) if retry_after and str(retry_after).isdigit() else min(300, 30 * (2 ** attempt))
   print("Serwer Wikimedia chwilowo niedostępny; ponawiam za", delay, "s:", error, flush=True)
   time.sleep(delay)
 raise RuntimeError("Nie udało się pobrać danych z Wikimedia Commons: " + str(last_error))

def api(p):
 p.update(format="json", maxlag="5")
 url = API + "?" + urllib.parse.urlencode(p)
 return json.loads(fetch(url, timeout=60).decode("utf-8"))
credits=["Koci Świat – zdjęcia ras kotów","Zdjęcia pobrane z otwartych źródeł; autorzy i licencje poniżej.",""]
used_titles=set()

# Szybkie, gotowe zdjęcia z publicznego zbioru Wikimedia z pełnymi metadanymi.
# Zamiast odpytania Commons osobno dla tych ras, pobieramy wybrany plik bezpośrednio z GitHuba.
DATASET_API="https://api.github.com/repos/CatInBeard/cat-breeds-dataset/git/trees/main?recursive=1"
DATASET_RAW="https://raw.githubusercontent.com/CatInBeard/cat-breeds-dataset/main/images/"
DATASET_META="https://raw.githubusercontent.com/CatInBeard/cat-breeds-dataset/main/images_metadata.csv"
DATASET_BREEDS={
 "sphynx":"breed_sphynx",
 "cornish_rex":"breed_cornish_rex",
 "devon_rex":"breed_devon_rex",
 "main_coon":"breed_maine_coon"
}
try:
 tree=json.loads(fetch(DATASET_API).decode("utf-8")).get("tree",[])
 meta_text=fetch(DATASET_META).decode("utf-8-sig")
 metadata={}
 for row in __import__("csv").DictReader(meta_text.splitlines()):
  metadata[row.get("filename","")]=row
 for breed,image_name in DATASET_BREEDS.items():
  candidates=[x for x in tree if x.get("path","").startswith("images/"+breed+"_") and x.get("path","").lower().endswith(".jpg")]
  candidates.sort(key=lambda x:x.get("size",0),reverse=True)
  selected=None
  for item in candidates:
   filename=item["path"].split("/")[-1]
   row=metadata.get(filename,{})
   source=row.get("wikimedia_link","")
   if source and source not in used_titles and item.get("size",0)>=25000:
    selected=(item,row,source); break
  if not selected:
   print("Zbiór open source nie ma zdjęcia dla:",breed,flush=True)
   continue
  item,row,source=selected
  raw=fetch(DATASET_RAW+urllib.parse.quote(item["path"].split("/")[-1]))
  if len(raw)<20000: raise RuntimeError("Plik zdjęcia jest niekompletny: "+item["path"])
  with open(os.path.join(OUT,image_name+".jpg"),"wb") as f:f.write(raw)
  used_titles.add(source)
  credits += [image_name,"Plik: "+item["path"].split("/")[-1],"Autor: "+row.get("author","Autor niepodany"),"Licencja: "+row.get("license_type","CC BY-SA 4.0"),"Źródło: "+source,"Informacje o autorze: "+row.get("author_link",""),""]
  print("Pobrano z gotowego zbioru:",image_name,len(raw),"bytes",flush=True)
except Exception as error:
 print("Gotowy zbiór zdjęć niedostępny, przechodzę do Wikimedia Commons:",error,flush=True)
for name,cat in BREEDS.items():
 if os.path.exists(os.path.join(OUT,name+".jpg")):
  print("Zdjęcie już pobrane z otwartego zbioru:",name,flush=True)
  continue
 print("Szukam:",cat, flush=True)
 try:
  data=api({"action":"query","generator":"categorymembers","gcmtitle":cat,"gcmtype":"file","gcmlimit":"100","prop":"imageinfo","iiprop":"url|size|extmetadata","iiurlwidth":"1400"})
  choices=[]
  for p in data.get("query",{}).get("pages",{}).values():
   ii=(p.get("imageinfo") or [{}])[0]; title=p.get("title","")
   if title not in used_titles and ii.get("thumburl") and re.search(r"\.(jpg|jpeg|png)$",title,re.I) and ii.get("width",0)>=700 and ii.get("height",0)>=500:
    choices.append((ii.get("width",0)*ii.get("height",0),title,ii))
  if not choices:
   query=cat.replace("Category:Studio portrait photographs of ","").replace("Category:","").replace(" cats"," cat")
   data=api({"action":"query","generator":"search","gsrsearch":query+" cat breed","gsrnamespace":"6","gsrlimit":"30","prop":"imageinfo","iiprop":"url|size|extmetadata","iiurlwidth":"1400"})
   for p in data.get("query",{}).get("pages",{}).values():
    ii=(p.get("imageinfo") or [{}])[0]; title=p.get("title","")
    if title not in used_titles and ii.get("thumburl") and re.search(r"\.(jpg|jpeg|png)$",title,re.I) and ii.get("width",0)>=700 and ii.get("height",0)>=500:
     choices.append((ii.get("width",0)*ii.get("height",0),title,ii))
  if not choices:
   raise RuntimeError("Brak unikalnego zdjęcia dla rasy: "+cat+"; nie używam zdjęć innych ras jako zamienników")
  _,title,ii=max(choices,key=lambda x:x[0])
  used_titles.add(title)
  raw=fetch(ii["thumburl"], timeout=90)
  if len(raw)<30000: raise RuntimeError("Zdjęcie za małe: "+title)
  with open(os.path.join(OUT,name+".jpg"),"wb") as f:f.write(raw)
  m=ii.get("extmetadata",{})
  strip=lambda x:html.unescape(re.sub("<[^>]+>","",x or ""))
  author=strip(m.get("Artist",{}).get("value","Autor niepodany"))
  lic=strip(m.get("LicenseShortName",{}).get("value","Licencja na stronie źródłowej"))
  url="https://commons.wikimedia.org/wiki/"+urllib.parse.quote(title.replace(" ","_"))
  credits += [name, "Plik: "+title, "Autor: "+author, "Licencja: "+lic, "Źródło: "+url, ""]
  print("Pobrano",name,len(raw),"bytes", flush=True)
  time.sleep(5.0)
 except Exception as error:
  print("Pominięto rasę bez dostępnego zdjęcia:", name, "-", error, flush=True)
  # Nie wstrzymuj całego budowania na minutę po pojedynczej brakującej rasie.
with open(os.path.join(ASSETS,"breed_photo_credits.txt"),"w",encoding="utf-8") as f:f.write("\n".join(credits))
