"""Verify that Trivy identified the Maven coordinate inside each physical JAR."""
import json
import sys
from pathlib import Path

runtime, reports = map(Path, sys.argv[1:])
dependencies = json.loads((reports / "dependencies.json").read_text())
library = json.loads((reports / "jar.json").read_text())
trivy = json.loads((reports / "trivy-runtime.json").read_text())

expected = {}
for dep in dependencies:
    if dep["scope"] in {"compile", "runtime"}:
        group, artifact, version = dep["group"], dep["artifact"], dep["version"]
        classifier = "-" + dep["classifier"] if dep.get("classifier") else ""
        filename = f"{artifact}-{version}{classifier}.jar"
        path = "/".join([group.replace(".", "/"), artifact, version, filename])
        expected[path] = (f"{group}:{artifact}", version)
if not expected:
    sys.exit("Empty Maven runtime inventory")
component, = library["artifacts"]
expected[library["jar"]] = (f"{component['group']}:{component['artifact']}", component["version"])

files = {p.relative_to(runtime).as_posix() for p in runtime.rglob("*.jar")}
if files != expected.keys():
    sys.exit(f"Runtime JAR inventory differs. Missing: {sorted(expected.keys() - files)}. "
             f"Unexpected: {sorted(files - expected.keys())}")

identified = {(p.get("FilePath"), p.get("Name"), p.get("Version"))
              for result in trivy.get("Results", []) if result.get("Type") == "jar"
              for p in result.get("Packages", [])}
missing = [f"{path} ({name}@{version})" for path, (name, version) in expected.items()
           if (path, name, version) not in identified]
if missing:
    sys.exit("Trivy did not identify these runtime JARs:\n" + "\n".join(sorted(missing)))
print(f"Verified the path, package and version of all {len(files)} runtime JARs")
