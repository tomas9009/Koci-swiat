import os,re,json,time,html,urllib.parse,urllib.request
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
"breed_abyssinian":"Category:Studio portrait photographs of Abyssinian cats"}
def api(p):
 p.update(format="json")
 req=urllib.request.Request(API+"?"+urllib.parse.urlencode(p),headers={"User-Agent":"KociSwiatAndroid/1.0"})
 with urllib.request.urlopen(req,timeout=45) as r:return json.load(r)
credits=["Koci Świat – zdjęcia ras kotów","Zdjęcia pobierane z Wikimedia Commons; szczegóły licencji poniżej.",""]
for name,cat in BREEDS.items():
 print("Szukam:",cat)
 data=api({"action":"query","generator":"categorymembers","gcmtitle":cat,"gcmtype":"file","gcmlimit":"100","prop":"imageinfo","iiprop":"url|size|extmetadata","iiurlwidth":"1400"})
 choices=[]
 for p in data.get("query",{}).get("pages",{}).values():
  ii=(p.get("imageinfo") or [{}])[0]; title=p.get("title","")
  if ii.get("thumburl") and re.search(r"\.(jpg|jpeg|png)$",title,re.I) and ii.get("width",0)>=900 and ii.get("height",0)>=700:
   choices.append((ii.get("width",0)*ii.get("height",0),title,ii))
 if not choices: raise RuntimeError("Brak odpowiedniego zdjęcia: "+cat)
 _,title,ii=max(choices,key=lambda x:x[0])
 req=urllib.request.Request(ii["thumburl"],headers={"User-Agent":"KociSwiatAndroid/1.0"})
 with urllib.request.urlopen(req,timeout=60) as r: raw=r.read()
 if len(raw)<30000: raise RuntimeError("Zdjęcie za małe: "+title)
 with open(os.path.join(OUT,name+".jpg"),"wb") as f:f.write(raw)
 m=ii.get("extmetadata",{})
 strip=lambda x:html.unescape(re.sub("<[^>]+>","",x or ""))
 author=strip(m.get("Artist",{}).get("value","Autor niepodany"))
 lic=strip(m.get("LicenseShortName",{}).get("value","Licencja na stronie źródłowej"))
 url="https://commons.wikimedia.org/wiki/"+urllib.parse.quote(title.replace(" ","_"))
 credits += [name, "Plik: "+title, "Autor: "+author, "Licencja: "+lic, "Źródło: "+url, ""]
 print("Pobrano",name,len(raw),"bytes")
 time.sleep(.25)
with open(os.path.join(ASSETS,"breed_photo_credits.txt"),"w",encoding="utf-8") as f:f.write("\n".join(credits))
