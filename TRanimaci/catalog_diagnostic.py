import urllib.request
from html.parser import HTMLParser
from urllib.parse import urljoin, urlsplit

class Links(HTMLParser):
    def __init__(self):
        super().__init__()
        self.anime = set()
        self.video = set()
    def handle_starttag(self, tag, attrs):
        if tag != "a": return
        u = urlsplit(urljoin("https://tranimaci.com/", dict(attrs).get("href", "")))
        if u.hostname not in ("tranimaci.com", "www.tranimaci.com"): return
        parts = u.path.strip("/").split("/")
        if parts[0] in ("tr", "en"): parts = parts[1:]
        if len(parts) == 2:
            if parts[0] == "anime": self.anime.add(u.path)
            if parts[0] == "video": self.video.add(u.path)
for path in ("/anime", "/yeni", "/populer", "/kategori/harem-anime"):
    try:
        with urllib.request.urlopen("https://tranimaci.com" + path, timeout=15) as r:
            data = r.read(4_000_000)
            links = Links()
            links.feed(data.decode("utf-8", errors="replace"))
            print(f"{path} HTTP {r.status}: bytes={len(data)} anime={len(links.anime)} video={len(links.video)}", flush=True)
    except Exception as e:
        print(f"{path}: {type(e).__name__}: {e}", flush=True)
