#!/usr/bin/env bash
set -euo pipefail

# Publishes BigMilkTune to GitHub (public repo + Release v1.2.0 with signed Phone & Wear OS APKs).
# Prerequisite: GitHub CLI authenticated (`gh auth login`).

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
REPO_NAME="${1:-BigMilkTune}"
TAG="v1.2.0"

cd "$ROOT_DIR"

if ! command -v gh >/dev/null 2>&1; then
  echo "Error: GitHub CLI (gh) not found. Install with: brew install gh"
  exit 1
fi

if ! gh auth status >/dev/null 2>&1; then
  echo "GitHub CLI is not authenticated yet. Running 'gh auth login'..."
  gh auth login --web -p https
fi

if [ ! -f "$ROOT_DIR/release-pack/BigMilkTune-phone-v1.2.0.apk" ] || \
   [ ! -f "$ROOT_DIR/release-pack/BigMilkTune-wear-v1.2.0.apk" ]; then
  echo "Error: Release APKs not found in release-pack/."
  exit 1
fi

GH_USER=$(gh api user --jq .login)
echo "Publishing to https://github.com/$GH_USER/$REPO_NAME ..."

if ! git remote get-url origin >/dev/null 2>&1; then
  gh repo create "$REPO_NAME" \
    --public \
    --source="$ROOT_DIR" \
    --remote=origin \
    --description "Free Multi-Instrument String Tuner & Haptic Metronome for Android and Wear OS" \
    --push
else
  git push -u origin main
fi

if gh release view "$TAG" >/dev/null 2>&1; then
  echo "Release $TAG already exists. Updating assets..."
  gh release upload "$TAG" \
    "$ROOT_DIR/release-pack/BigMilkTune-phone-v1.2.0.apk" \
    "$ROOT_DIR/release-pack/BigMilkTune-wear-v1.2.0.apk" \
    "$ROOT_DIR/release-pack/SHA256SUMS.txt" \
    --clobber
else
  gh release create "$TAG" \
    "$ROOT_DIR/release-pack/BigMilkTune-phone-v1.2.0.apk" \
    "$ROOT_DIR/release-pack/BigMilkTune-wear-v1.2.0.apk" \
    "$ROOT_DIR/release-pack/SHA256SUMS.txt" \
    --title "BigMilkTune v1.2.0 (Android 7+ & Wear OS 2+)" \
    --notes-file "$ROOT_DIR/release-pack/RELEASE_NOTES.md"
fi

echo ""
echo "======================================================"
echo "BigMilkTune published successfully!"
echo "Repository  : https://github.com/$GH_USER/$REPO_NAME"
echo "Release APKs: https://github.com/$GH_USER/$REPO_NAME/releases/tag/$TAG"
echo "Website     : https://$GH_USER.github.io/$REPO_NAME/"
echo "======================================================"
