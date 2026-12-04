#!/usr/bin/env python3
"""A tiny fake Xtream Codes panel for the screenshot run.

Serves just enough of the Xtream API for the app to log in and show its categories: live, movies and series with
Arabic category names. No streams are served - the screenshots only show the browsing screens.

Usage: python3 tools/fake_xtream.py 8000
"""
import json
import sys
from http.server import BaseHTTPRequestHandler, HTTPServer
from urllib.parse import parse_qs, urlparse

LIVE_CATS = [("1", "قنوات عربية"), ("2", "أخبار"), ("3", "رياضة"), ("4", "أطفال")]
MOVIE_CATS = [("10", "أفلام عربية"), ("11", "أفلام أجنبية"), ("12", "أفلام أنيميشن")]
SERIES_CATS = [("20", "مسلسلات عربية"), ("21", "مسلسلات تركية"), ("22", "دراما")]


def streams(cats, prefix, kind):
    out = []
    n = 0
    for cid, name in cats:
        for i in range(1, 7):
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

    def do_GET(self):
        u = urlparse(self.path)
        q = {k: v[0] for k, v in parse_qs(u.query).items()}
        action = q.get("action", "")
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
                body = streams(LIVE_CATS, "live", "live")
            elif action == "get_vod_streams":
                body = streams(MOVIE_CATS, "vod", "vod")
            elif action == "get_series":
                body = streams(SERIES_CATS, "series", "series")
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
