"""Génère 24 avatars SVG (visages de joueurs) dans frontend/public/avatars/av-01.svg … av-24.svg.
Usage : python scripts/gen_avatars.py   (déterministe : mêmes fichiers à chaque exécution)"""
import os
import random

COUNT = 24
OUT = os.path.join(os.path.dirname(__file__), "..", "frontend", "public", "avatars")

SKIN = ["#f6d2b0", "#e8b98d", "#d39a6a", "#b87a4b", "#8d5a34", "#6b4226"]
HAIR = ["#1b1b1f", "#3a2418", "#6b3f1d", "#a8672b", "#d9b34a", "#c0392b", "#7d3cff", "#00b4d8", "#ff4d8d"]
BG = [("#7c5cff", "#22d3ee"), ("#ff3d71", "#ff7a45"), ("#19e68c", "#22d3ee"), ("#ffb020", "#ff3d71"),
      ("#3b82f6", "#7c5cff"), ("#f472b6", "#7c5cff"), ("#14b8a6", "#3b82f6"), ("#f59e0b", "#ef4444")]
SHIRT = ["#1f2937", "#111827", "#312e81", "#7f1d1d", "#064e3b", "#4c1d95", "#0f172a"]


def hair_back(style, c):
    if style == "long":
        return f'<path d="M20 48 Q18 14 50 14 Q82 14 80 48 L84 86 L16 86 Z" fill="{c}"/>'
    if style == "bun":
        return f'<circle cx="50" cy="12" r="9" fill="{c}"/>'
    return ""


def hair_front(style, c):
    if style == "short":
        return f'<path d="M25 44 Q24 18 50 18 Q76 18 75 44 Q66 30 50 31 Q34 30 25 44Z" fill="{c}"/>'
    if style == "spiky":
        return (f'<path d="M24 46 L26 22 L36 32 L42 16 L50 30 L58 16 L64 32 L74 22 L76 46 '
                f'Q66 32 50 33 Q34 32 24 46Z" fill="{c}"/>')
    if style == "long":
        return f'<path d="M25 46 Q26 20 50 20 Q74 20 75 46 Q62 30 50 32 Q38 30 25 46Z" fill="{c}"/>'
    if style == "bun":
        return f'<path d="M26 44 Q28 20 50 20 Q72 20 74 44 Q62 31 50 32 Q38 31 26 44Z" fill="{c}"/>'
    if style == "mohawk":
        return f'<path d="M43 30 L46 8 L54 8 L57 30 Q50 26 43 30Z" fill="{c}"/>'
    if style == "cap":
        return (f'<path d="M23 44 Q24 17 50 17 Q76 17 77 44Z" fill="{c}"/>'
                f'<rect x="20" y="40" width="60" height="7" rx="3" fill="{c}" opacity=".85"/>')
    return ""  # chauve


def face(rng, i):
    skin = rng.choice(SKIN)
    hair = rng.choice(HAIR)
    style = rng.choice(["short", "spiky", "long", "bun", "mohawk", "cap", "short", "bald"])
    g1, g2 = BG[i % len(BG)]
    shirt = rng.choice(SHIRT)
    eyes = rng.choice(["dot", "dot", "happy", "wide"])
    mouth = rng.choice(["smile", "smile", "grin", "smirk"])
    extra = rng.choice(["none", "glasses", "headset", "headset", "beard", "none"])
    blush = rng.random() < 0.35

    s = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">',
         f'<defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="{g1}"/>'
         f'<stop offset="1" stop-color="{g2}"/></linearGradient></defs>',
         '<rect width="100" height="100" fill="url(#g)"/>',
         f'<circle cx="82" cy="18" r="16" fill="#fff" opacity=".12"/>',
         hair_back(style, hair),
         f'<path d="M14 100 Q16 74 50 72 Q84 74 86 100Z" fill="{shirt}"/>',
         f'<rect x="43" y="62" width="14" height="14" rx="5" fill="{skin}"/>',
         f'<ellipse cx="50" cy="46" rx="25" ry="28" fill="{skin}"/>',
         f'<ellipse cx="25" cy="48" rx="4" ry="6" fill="{skin}"/><ellipse cx="75" cy="48" rx="4" ry="6" fill="{skin}"/>']
    if extra == "beard":
        s.append(f'<path d="M27 52 Q30 78 50 78 Q70 78 73 52 Q66 66 50 66 Q34 66 27 52Z" fill="{hair}"/>')
    s.append(hair_front(style, hair))
    if blush:
        s.append('<circle cx="35" cy="56" r="4.5" fill="#ff6b8a" opacity=".35"/><circle cx="65" cy="56" r="4.5" fill="#ff6b8a" opacity=".35"/>')
    ink = "#1b1530"
    if eyes == "dot":
        s.append(f'<circle cx="40" cy="47" r="3.2" fill="{ink}"/><circle cx="60" cy="47" r="3.2" fill="{ink}"/>')
    elif eyes == "wide":
        s.append(f'<circle cx="40" cy="47" r="5" fill="#fff"/><circle cx="60" cy="47" r="5" fill="#fff"/>'
                 f'<circle cx="41" cy="47" r="2.6" fill="{ink}"/><circle cx="61" cy="47" r="2.6" fill="{ink}"/>')
    else:
        s.append(f'<path d="M35 48 Q40 42 45 48" stroke="{ink}" stroke-width="2.6" fill="none" stroke-linecap="round"/>'
                 f'<path d="M55 48 Q60 42 65 48" stroke="{ink}" stroke-width="2.6" fill="none" stroke-linecap="round"/>')
    if mouth == "smile":
        s.append(f'<path d="M41 59 Q50 67 59 59" stroke="{ink}" stroke-width="2.6" fill="none" stroke-linecap="round"/>')
    elif mouth == "grin":
        s.append(f'<path d="M40 58 Q50 70 60 58Z" fill="{ink}"/><path d="M43 59.5 Q50 62 57 59.5" stroke="#fff" stroke-width="2" fill="none"/>')
    else:
        s.append(f'<path d="M42 61 Q50 64 58 58" stroke="{ink}" stroke-width="2.6" fill="none" stroke-linecap="round"/>')
    if extra == "glasses":
        s.append(f'<rect x="31" y="41" width="16" height="12" rx="4" fill="none" stroke="{ink}" stroke-width="2.4"/>'
                 f'<rect x="53" y="41" width="16" height="12" rx="4" fill="none" stroke="{ink}" stroke-width="2.4"/>'
                 f'<path d="M47 46 H53" stroke="{ink}" stroke-width="2.4"/>')
    if extra == "headset":
        s.append(f'<path d="M23 50 Q22 14 50 14 Q78 14 77 50" stroke="#e5e7eb" stroke-width="4" fill="none" stroke-linecap="round"/>'
                 f'<rect x="17" y="44" width="9" height="15" rx="4" fill="#e5e7eb"/><rect x="74" y="44" width="9" height="15" rx="4" fill="#e5e7eb"/>'
                 f'<path d="M22 58 Q26 70 40 68" stroke="#e5e7eb" stroke-width="3" fill="none" stroke-linecap="round"/>'
                 f'<circle cx="41" cy="68" r="3" fill="#ff3d71"/>')
    s.append("</svg>")
    return "".join(s)


def main():
    os.makedirs(OUT, exist_ok=True)
    for i in range(COUNT):
        rng = random.Random(1000 + i)
        with open(os.path.join(OUT, f"av-{i + 1:02d}.svg"), "w", encoding="utf-8") as f:
            f.write(face(rng, i))
    # avatar neutre pour les comptes supprimés
    with open(os.path.join(OUT, "deleted.svg"), "w", encoding="utf-8") as f:
        f.write('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"><rect width="100" height="100" fill="#3a3f55"/>'
                '<circle cx="50" cy="40" r="17" fill="#6b7190"/><path d="M18 100 Q20 66 50 64 Q80 66 82 100Z" fill="#6b7190"/></svg>')
    print(f"{COUNT} avatars générés dans {os.path.abspath(OUT)}")


if __name__ == "__main__":
    main()
