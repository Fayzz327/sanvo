"""Build the release feed from the actual IPA and reject mismatched bundles."""
import json
import plistlib
import sys
from datetime import datetime, timezone
from pathlib import Path
from zipfile import ZipFile

ipa = Path(sys.argv[1])
repository = sys.argv[2]
version = Path("VERSION").read_text().strip()
source = json.loads(Path("altstore-source.json").read_text(encoding="utf-8"))
app = source["apps"][0]
with ZipFile(ipa) as archive:
    root = "Payload/Sanvo.app/"
    main = plistlib.loads(archive.read(root + "Info.plist"))
    widget = plistlib.loads(archive.read(root + "PlugIns/SanvoWidget.appex/Info.plist"))

for info, suffix in ((main, ""), (widget, ".widget")):
    if info["CFBundleIdentifier"] != app["bundleIdentifier"] + suffix:
        raise ValueError("Unexpected bundle ID in IPA")
    if info["CFBundleShortVersionString"] != version:
        raise ValueError("IPA version differs from VERSION")
    if info["CFBundleVersion"] != main["CFBundleVersion"]:
        raise ValueError("Widget and app have different build numbers")

app["versions"] = [{
    "version": version,
    "buildVersion": main["CFBundleVersion"],
    "date": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
    "downloadURL": f"https://github.com/{repository}/releases/download/v{version}/Sanvo.ipa",
    "size": ipa.stat().st_size,
    "minOSVersion": main["MinimumOSVersion"],
}]
ipa.with_name("altstore-source.json").write_text(
    json.dumps(source, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
)
