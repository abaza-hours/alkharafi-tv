#!/usr/bin/env python3
"""Print the centre of the first UI node whose text or content description contains ARG1, from an uiautomator dump.

Usage: tap.py /tmp/ui.xml "some text"   ->  "540 1200" (empty when the node is not on screen)
"""
import re
import sys
import xml.etree.ElementTree as ET

path, wants = sys.argv[1], sys.argv[2:]
try:
    tree = ET.parse(path)
except Exception:
    sys.exit(0)
import os
wide = os.environ.get("WIDE") == "1"
for want in wants:
  best = None
  best_area = -1
  for node in tree.iter("node"):
    text = (node.get("text") or "") + " " + (node.get("content-desc") or "")
    if want and want in text:
        bounds = re.findall(r"\d+", node.get("bounds") or "")
        if len(bounds) == 4:
            x1, y1, x2, y2 = (int(b) for b in bounds)
            if not wide:
                print((x1 + x2) // 2, (y1 + y2) // 2)
                sys.exit(0)
            area = (x2 - x1) * (y2 - y1)
            if area > best_area:
                best_area = area
                best = ((x1 + x2) // 2, (y1 + y2) // 2)
  if best is not None:
      print(best[0], best[1])
      sys.exit(0)
