#!/usr/bin/env python3
"""A tiny fake Xtream Codes panel for the screenshot run.

Serves just enough of the Xtream API for the app to log in and show its categories: live, movies and series with
Arabic category names. No streams are served - the screenshots only show the browsing screens.

Usage: python3 tools/fake_xtream.py 8000

Set SCALE=20 for a realistic large playlist (about 1500 live channels, 3000 movies, 1200 series).
Set MEDIA_DIR to a folder holding test.mp4 to make every stream address serve that file, so the player can
actually start and the tap-to-first-frame time can be measured.
"""
import json
import os
import re
import sys
from http.server import BaseHTTPRequestHandler, HTTPServer
from urllib.parse import parse_qs, urlparse

BASE_LIVE = [("1", "قنوات عربية"), ("2", "أخبار"), ("3", "رياضة"), ("4", "أطفال")]
BASE_MOVIE = [("10", "أفلام عربية"), ("11", "أفلام أجنبية"), ("12", "أفلام أنيميشن")]
BASE_SERIES = [("20", "مسلسلات عربية"), ("21", "مسلسلات تركية"), ("22", "دراما")]

SCALE = max(1, int(os.environ.get("SCALE", "1")))
MEDIA_DIR = os.environ.get("MEDIA_DIR", "")


def expand(base, per_cat, target):
    """Repeats the base categories until the total channel count reaches target."""
    out = []
    k = 0
    while len(out) * per_cat < target:
        for cid, name in base:
            out.append((f"{cid}{k}", name if k == 0 else f"{name} {k + 1}"))
        k += 1
        if k > 200:
            break
    return out


if SCALE > 1:
    LIVE_CATS = expand(BASE_LIVE, 25, 1500)
    MOVIE_CATS = expand(BASE_MOVIE, 75, 3000)
    SERIES_CATS = expand(BASE_SERIES, 60, 1200)
    LIVE_PER, MOVIE_PER, SERIES_PER = 25, 75, 60
else:
    LIVE_CATS, MOVIE_CATS, SERIES_CATS = BASE_LIVE, BASE_MOVIE, BASE_SERIES
    LIVE_PER = MOVIE_PER = SERIES_PER = 6


def streams(cats, prefix, kind, per=6):
    out = []
    n = 0
    for cid, name in cats:
        for i in range(1, per + 1):
            n += 1
            row = {"num": n, "name": f"{name} {i}", "stream_id": n, "stream_icon": "",
                   "category_id": cid, "container_extension": "mp4", "rating": "7.5"}
            if kind == "series":
                row["series_id"] = n
            out.append(row)
    return out


class Handler(BaseHTTPRequestHandler):
    def log_message(self, *a):
        pass

    def serve_media(self):
        """Serves test.mp4 for every stream address, with Range support so the player can seek."""
        path = os.path.join(MEDIA_DIR, "test.mp4")
        if not os.path.exists(path):
            self.send_error(404)
            return
        with open(path, "rb") as f:
            data = f.read()
        rng = self.headers.get("Range", "")
        start, end = 0, len(data) - 1
        m = re.match(r"bytes=(\d*)-(\d*)", rng or "")
        if m:
            if m.group(1):
                start = int(m.group(1))
            if m.group(2):
                end = min(int(m.group(2)), len(data) - 1)
            if start >= len(data):
                self.send_error(416)
                return
            self.send_response(206)
            self.send_header("Content-Range", f"bytes {start}-{end}/{len(data)}")
        else:
            self.send_response(200)
        chunk = data[start:end + 1]
        self.send_header("Content-Type", "video/mp4")
        self.send_header("Accept-Ranges", "bytes")
        self.send_header("Content-Length", str(len(chunk)))
        self.end_headers()
        self.wfile.write(chunk)

    def do_GET(self):
        u = urlparse(self.path)
        q = {k: v[0] for k, v in parse_qs(u.query).items()}
        action = q.get("action", "")
        if MEDIA_DIR and re.search(r"/(live|movie|series)/", u.path):
            return self.serve_media()
        if u.path.endswith("player_api.php"):
            if not action:
                body = {"user_info": {"username": q.get("username", ""), "password": q.get("password", ""),
                                      "auth": 1, "status": "Active", "exp_date": None, "is_trial": "0",
                                      "active_cons": "1", "created_at": "1700000000", "max_connections": "3"},
                        "server_info": {"url": "10.0.2.2", "port": "8000", "https_port": "8443",
                                        "server_protocol": "http", "timezone": "Africa/Cairo"}}
            elif action == "get_live_categories":
                body = [{"category_id": c, "category_name": n, "parent_id": 0} for c, n in LIVE_CATS]
            elif action == "get_vod_categories":
                body = [{"category_id": c, "category_name": n, "parent_id": 0} for c, n in MOVIE_CATS]
            elif action == "get_series_categories":
                body = [{"category_id": c, "category_name": n, "parent_id": 0} for c, n in SERIES_CATS]
            elif action == "get_live_streams":
                body = streams(LIVE_CATS, "live", "live", LIVE_PER)
            elif action == "get_vod_streams":
                body = streams(MOVIE_CATS, "vod", "vod", MOVIE_PER)
            elif action == "get_series":
                body = streams(SERIES_CATS, "series", "series", SERIES_PER)
            elif action == "get_vod_info":
                body = {"info": {"name": "فيلم تجريبي", "plot": "وصف", "movie_image": ""}, "movie_data": {}}
            elif action == "get_series_info":
                body = {"seasons": [], "info": {"name": "مسلسل تجريبي", "cover": ""}, "episodes": {}}
            else:
                body = []
        elif u.path.endswith("get.php"):
            body = "#EXTM3U\n"
        elif u.path.endswith(".xml"):
            body = '<?xml version="1.0"?><tv></tv>'
        else:
            body = "ok"
        raw = body.encode() if isinstance(body, str) else json.dumps(body, ensure_ascii=False).encode()
        self.send_response(200)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)


if __name__ == "__main__":
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 8000
    HTTPServer(("0.0.0.0", port), Handler).serve_forever()
