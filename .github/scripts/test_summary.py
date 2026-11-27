#!/usr/bin/env python3
"""Write a pass/fail summary of a test run to the GitHub job summary.

Usage: test_summary.py <title> <surefire-reports dir> [<surefire-reports dir> ...]

Reads TestNG's testng-results.xml in each directory. A test that failed and then passed on its retry is
listed as flaky; it doesn't count as a failure (the build already decided that).
"""
import os
import sys
import xml.etree.ElementTree as ET
from pathlib import Path


def read(directory: Path):
    results = {}  # name -> list of statuses in run order
    path = directory / "testng-results.xml"
    if not path.exists():
        return None
    root = ET.parse(path).getroot()
    tests = list(root.iter("test"))
    for test in tests:
        # The same method can run in several <test> blocks (e.g. Desktop and Mobile): keep them apart
        block = f"[{test.get('name')}] " if len(tests) > 1 else ""
        for cls in test.iter("class"):
            cls_name = cls.get("name", "").rsplit(".", 1)[-1]
            for m in cls.iter("test-method"):
                if m.get("is-config") == "true":
                    continue
                params = [p.findtext("value", "").strip() for p in m.iter("param")]
                name = f"{block}{cls_name}.{m.get('name')}" + (f"({', '.join(params)})" if params else "")
                results.setdefault(name, []).append((m.get("status"), m.get("retried") == "true"))
    return results


def main():
    title, dirs = sys.argv[1], [Path(d) for d in sys.argv[2:]]
    passed, failed, skipped, flaky = [], [], [], []
    found = False
    for d in dirs:
        results = read(d)
        if results is None:
            continue
        found = True
        prefix = f"[{d.parent.parent.name}] " if len(dirs) > 1 else ""
        for name, runs in results.items():
            final = [s for s, retried in runs if not retried] or [runs[-1][0]]
            status = final[-1]
            label = prefix + name
            if status == "PASS":
                (flaky if len(runs) > 1 else passed).append(label)
            elif status == "FAIL":
                failed.append(label)
            else:
                skipped.append(label)

    lines = [f"## {title}", ""]
    if not found:
        lines.append(":warning: No test results found (the build may have failed before tests ran).")
    else:
        icon = ":x:" if failed else ":white_check_mark:"
        total = len(passed) + len(failed) + len(skipped) + len(flaky)
        lines += [
            f"{icon} **{len(passed) + len(flaky)} passed, {len(failed)} failed, {len(skipped)} skipped** "
            f"of {total}" + (f" ({len(flaky)} passed on retry)" if flaky else ""),
            "",
        ]
        if failed:
            lines += ["### Failed", ""] + [f"- `{n}`" for n in sorted(failed)] + [""]
        if flaky:
            lines += ["### Passed on retry (flaky)", ""] + [f"- `{n}`" for n in sorted(flaky)] + [""]
        if skipped:
            lines += ["<details><summary>Skipped</summary>", ""] + [f"- `{n}`" for n in sorted(skipped)]
            lines += ["", "</details>", ""]

    text = "\n".join(lines) + "\n"
    out = os.environ.get("GITHUB_STEP_SUMMARY")
    if out:
        with open(out, "a", encoding="utf-8") as f:
            f.write(text)
    print(text)


if __name__ == "__main__":
    main()
