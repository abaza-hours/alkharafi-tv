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
for want in wants:
  for node in tree.iter("node"):
    text = (node.get("text") or "") + " " + (node.get("content-desc") or "")
    if want and want in text:
        bounds = re.findall(r"\d+", node.get("bounds") or "")
        if len(bounds) == 4:
            print((int(bounds[0]) + int(bounds[2])) // 2, (int(bounds[1]) + int(bounds[3])) // 2)
            sys.exit(0)
