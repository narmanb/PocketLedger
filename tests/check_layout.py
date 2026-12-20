"""Source-level safety net; an on-device tap still needs to be checked."""
from pathlib import Path
import re
source = Path("app/src/main/java/com/pocketledger/app/MainActivity.java").read_text()
assert "WindowInsets.Type.systemBars()" in source, "App never reads the Android system bar insets"
assert "WindowInsets.Type.displayCutout()" in source, "Cutouts are not accounted for"
assert re.search(r"view.setPadding\([^;]+\+ bottom\)", source), "Bottom inset is not applied to the root"
assert "getPreferences(0)" in source and 'putString("records"' in source, "Existing ledger storage contract changed"
print("Layout and storage source checks passed")
