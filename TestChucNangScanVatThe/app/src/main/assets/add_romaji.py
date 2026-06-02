import json
import re

# Try to import pykakasi, if not installed, we can still run but skip romaji or install it via subprocess
try:
    import pykakasi
except ImportError:
    import subprocess
    import sys
    print("Installing pykakasi...")
    subprocess.check_call([sys.executable, "-m", "pip", "install", "pykakasi"])
    import pykakasi

kakasi = pykakasi.kakasi()
kakasi.setMode('H', 'a') # Hiragana to ascii
kakasi.setMode('K', 'a') # Katakana to ascii
kakasi.setMode('J', 'a') # Japanese(kanji) to ascii
conv = kakasi.getConverter()

def to_romaji(text):
    # PyKakasi might output something like 'akoodion'. We can just use the default.
    result = conv.do(text)
    # Capitalize first letter
    if result:
        result = result[0].upper() + result[1:]
    return result

def main():
    # Read the existing translation script to extract the dictionary
    with open("translate_labels.py", "r", encoding="utf-8") as f:
        content = f.read()
    
    # Extract the dictionary string
    import ast
    dict_str = content[content.find("{"):content.find("}")+1]
    
    # Evaluate it
    translations = ast.literal_eval(dict_str)
    
    new_translations = {}
    for eng, trans in translations.items():
        # trans is like "アコーディオン (Đàn accordion)"
        # extract japanese and vietnamese
        match = re.match(r"(.*?)\s*\((.*?)\)", trans)
        if match:
            jap = match.group(1).strip()
            vie = match.group(2).strip()
            romaji = to_romaji(jap)
            # Format: 猫 (Neko) - Mèo
            new_trans = f"{jap} ({romaji}) - {vie}"
            new_translations[eng] = new_trans
        else:
            new_translations[eng] = trans

    with open("oiv7_original_labels.txt", "r", encoding="utf-8") as f:
        original_labels = [line.strip() for line in f if line.strip()]
        
    with open("oiv7_labels.txt", "w", encoding="utf-8") as out:
        for orig in original_labels:
            translated = new_translations.get(orig, orig)
            out.write(translated + "\n")
            
    print("Done generating labels with Romaji!")

if __name__ == "__main__":
    main()
