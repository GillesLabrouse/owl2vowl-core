"""Report the JUnit results from a single Maven Surefire run."""
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

totals = dict.fromkeys(("tests", "failures", "errors", "skipped"), 0)
for report in sorted(Path(sys.argv[1]).glob("TEST-*.xml")):
    suite = ET.parse(report).getroot()
    for key in totals:
        totals[key] += int(suite.attrib[key])

passed = totals["tests"] - totals["failures"] - totals["errors"] - totals["skipped"]
print("| Passed | Failed | Errors | Skipped |")
print("| ---: | ---: | ---: | ---: |")
print(f"| {passed} | {totals['failures']} | {totals['errors']} | {totals['skipped']} |")
if totals["tests"] <= totals["skipped"] or totals["failures"] or totals["errors"]:
    sys.exit("No tests ran successfully or a test failed. See the Surefire reports.")
