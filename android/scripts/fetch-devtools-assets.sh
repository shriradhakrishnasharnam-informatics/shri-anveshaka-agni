#!/usr/bin/env bash
# Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
# Copyright (C) 2026 Shriradhakrishnasharnam Informatics
# SPDX-License-Identifier: AGPL-3.0-or-later
#
# Fetches prebuilt official Chrome DevTools Frontend (via chii) + chobitsu CDP agent
# into android/app/src/main/assets/devtools/ and copies chobitsu.js into
# shriradhakrishna-devtools-agent/ for MAIN-world page injection, keeping total size < 35 MB.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ANDROID_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
TARGET_DIR="${ANDROID_DIR}/app/src/main/assets/devtools"
EXT_AGENT_DIR="${ANDROID_DIR}/app/src/main/assets/extensions/shriradhakrishna-devtools-agent"
WORK_DIR="${ANDROID_DIR}/.devtools-cache"
MAX_MB=35

mkdir -p "${WORK_DIR}"
rm -rf "${TARGET_DIR}"
mkdir -p "${TARGET_DIR}/front_end" "${EXT_AGENT_DIR}"

echo "[fetch-devtools] Resolving latest npm tarballs (chii prebuilt DevTools + chobitsu)..."
CHII_URL="$(npm view chii dist.tarball)"
CHOBITSU_URL="$(npm view chobitsu dist.tarball)"

echo "[fetch-devtools] Downloading prebuilt Chrome DevTools Frontend..."
curl -fsSL "${CHII_URL}" -o "${WORK_DIR}/chii.tgz"

echo "[fetch-devtools] Downloading chobitsu CDP agent..."
curl -fsSL "${CHOBITSU_URL}" -o "${WORK_DIR}/chobitsu.tgz"

echo "[fetch-devtools] Extracting front_end assets..."
rm -rf "${WORK_DIR}/dt_extract" "${WORK_DIR}/ch_extract"
mkdir -p "${WORK_DIR}/dt_extract" "${WORK_DIR}/ch_extract"

tar -xzf "${WORK_DIR}/chii.tgz" -C "${WORK_DIR}/dt_extract"
tar -xzf "${WORK_DIR}/chobitsu.tgz" -C "${WORK_DIR}/ch_extract"

SRC_FRONT_END="${WORK_DIR}/dt_extract/package/public/front_end"
if [[ ! -d "${SRC_FRONT_END}" ]]; then
  echo "[fetch-devtools] ERROR: Could not locate prebuilt public/front_end directory." >&2
  exit 1
fi

cp -r "${SRC_FRONT_END}/." "${TARGET_DIR}/front_end/"

# Locate chobitsu runtime bundle across package layouts
CHOBITSU_SRC=""
for candidate in \
  "${WORK_DIR}/ch_extract/package/dist/chobitsu.js" \
  "${WORK_DIR}/ch_extract/package/chobitsu.js" \
  "${WORK_DIR}/dt_extract/package/public/chobitsu.js"; do
  if [[ -f "${candidate}" ]]; then
    CHOBITSU_SRC="${candidate}"
    break
  fi
done

if [[ -z "${CHOBITSU_SRC}" ]]; then
  echo "[fetch-devtools] ERROR: Could not locate chobitsu.js in extracted tarballs!" >&2
  exit 1
fi

cp "${CHOBITSU_SRC}" "${TARGET_DIR}/chobitsu.js"
cp "${CHOBITSU_SRC}" "${EXT_AGENT_DIR}/chobitsu.js"
echo "[fetch-devtools] Installed chobitsu.js into devtools/ and shriradhakrishna-devtools-agent/"

if [[ -f "${WORK_DIR}/ch_extract/package/LICENSE" ]]; then
  cp "${WORK_DIR}/ch_extract/package/LICENSE" "${TARGET_DIR}/THIRD_PARTY_CHOBITSU_LICENSE"
fi
if [[ -f "${WORK_DIR}/dt_extract/package/LICENSE" ]]; then
  cp "${WORK_DIR}/dt_extract/package/LICENSE" "${TARGET_DIR}/THIRD_PARTY_DEVTOOLS_LICENSE"
fi

echo "[fetch-devtools] Trimming source maps, unused locales, and non-runtime files..."
find "${TARGET_DIR}" -type f \( \
  -name "*.map" -o -name "*.d.ts" -o -name "*.ts" -o -name "*.mts" -o -name "*.md" -o -name "*_test.js" \
\) -delete

if [[ -d "${TARGET_DIR}/front_end/core/i18n/locales" ]]; then
  find "${TARGET_DIR}/front_end/core/i18n/locales" -type f ! -name "en-US.json" -delete
fi

if [[ ! -f "${TARGET_DIR}/front_end/devtools_app.html" ]]; then
  echo "[fetch-devtools] ERROR: Expected front_end/devtools_app.html is missing!" >&2
  exit 1
fi

SIZE_KB="$(du -sk "${TARGET_DIR}" | awk '{print $1}')"
SIZE_MB="$(( (SIZE_KB + 1023) / 1024 ))"
echo "[fetch-devtools] Bundled DevTools asset size: ${SIZE_MB} MB (${SIZE_KB} KB)"

if (( SIZE_MB > MAX_MB )); then
  echo "[fetch-devtools] ERROR: DevTools bundle (${SIZE_MB} MB) exceeds ${MAX_MB} MB budget!" >&2
  exit 1
fi

rm -rf "${WORK_DIR}"
echo "[fetch-devtools] Done. Verified offline prebuilt DevTools bundle at ${TARGET_DIR} (${SIZE_MB} MB)."
