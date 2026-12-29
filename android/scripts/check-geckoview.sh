#!/usr/bin/env bash
# Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
# Copyright (C) 2026 B. R. Shriradhakrishnasharnam & Shriradhakrishnasharnam Informatics
# SPDX-License-Identifier: AGPL-3.0-or-later
#
# Checks Mozilla's official Maven repository for the latest stable GeckoView release,
# compares it against android/gradle/libs.versions.toml, and emits GitHub Actions outputs.
#
# Usage:
#   ./android/scripts/check-geckoview.sh           # Check only
#   ./android/scripts/check-geckoview.sh --apply   # Bump libs.versions.toml in place

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/../.." && pwd)"
TOML_FILE="${REPO_ROOT}/android/gradle/libs.versions.toml"
METADATA_URL="https://maven.mozilla.org/maven2/org/mozilla/geckoview/geckoview/maven-metadata.xml"
APPLY=false

if [[ "${1:-}" == "--apply" ]]; then
  APPLY=true
fi

if [[ ! -f "${TOML_FILE}" ]]; then
  echo "ERROR: ${TOML_FILE} not found" >&2
  exit 1
fi

CURRENT_VERSION="$(sed -nE 's/^geckoview[[:space:]]*=[[:space:]]*"([^"]+)".*/\1/p' "${TOML_FILE}" | head -n 1)"
if [[ -z "${CURRENT_VERSION}" ]]; then
  echo "ERROR: Could not parse geckoview version from ${TOML_FILE}" >&2
  exit 1
fi

LATEST_VERSION="$(curl -fsSL "${METADATA_URL}" | python3 -c '
import re, sys, xml.etree.ElementTree as ET
root = ET.parse(sys.stdin).getroot()
stable = []
for v in root.findall("./versioning/versions/version"):
    txt = (v.text or "").strip()
    if re.fullmatch(r"\d+\.\d+\.\d{14}", txt):
        stable.append(txt)
if not stable:
    sys.exit("No stable GeckoView versions found")
stable.sort(key=lambda s: tuple(int(p) for p in s.split(".")))
print(stable[-1])
')"

CURRENT_MAJOR="${CURRENT_VERSION%%.*}"
LATEST_MAJOR="${LATEST_VERSION%%.*}"

NEEDS_UPDATE="false"
UPDATE_TYPE="none"

if [[ "${CURRENT_VERSION}" != "${LATEST_VERSION}" ]]; then
  CMP="$(python3 -c '
import sys
a = tuple(int(x) for x in sys.argv[1].split("."))
b = tuple(int(x) for x in sys.argv[2].split("."))
print("newer" if b > a else "older_or_same")
' "${CURRENT_VERSION}" "${LATEST_VERSION}")"
  if [[ "${CMP}" == "newer" ]]; then
    NEEDS_UPDATE="true"
    if (( LATEST_MAJOR > CURRENT_MAJOR )); then
      UPDATE_TYPE="major"
    else
      UPDATE_TYPE="patch"
    fi
  fi
fi

echo "Current GeckoView: ${CURRENT_VERSION}"
echo "Latest  GeckoView: ${LATEST_VERSION}"
echo "Needs update:      ${NEEDS_UPDATE}"
echo "Update type:       ${UPDATE_TYPE}"

if [[ -n "${GITHUB_OUTPUT:-}" ]]; then
  {
    echo "current_version=${CURRENT_VERSION}"
    echo "latest_version=${LATEST_VERSION}"
    echo "needs_update=${NEEDS_UPDATE}"
    echo "update_type=${UPDATE_TYPE}"
  } >> "${GITHUB_OUTPUT}"
fi

if [[ "${APPLY}" == "true" && "${NEEDS_UPDATE}" == "true" ]]; then
  sed -i -E "s|^geckoview[[:space:]]*=[[:space:]]*\"[^\"]+\"|geckoview = \"${LATEST_VERSION}\"|" "${TOML_FILE}"
  echo "Updated ${TOML_FILE} -> geckoview = \"${LATEST_VERSION}\""
fi
