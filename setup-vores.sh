#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
command -v git >/dev/null || { echo "Git is required." >&2; exit 1; }
clone_module() {
  local url="$1" dest="$2" branch="${3:-}"
  if [[ -d "$dest/.git" ]]; then echo "[OK] $dest already cloned"; return; fi
  if [[ -d "$dest" ]]; then
    if [[ -n "$(find "$dest" -mindepth 1 -maxdepth 1 -print -quit 2>/dev/null)" ]]; then
      echo "[USE] $dest already contains packaged source; keeping it."
      return
    fi
    rmdir "$dest"
  fi
  if [[ -n "$branch" ]]; then git clone --depth 1 --branch "$branch" "$url" "$dest"; else git clone --depth 1 "$url" "$dest"; fi
}
clone_module https://github.com/MobileGL-Dev/MobileGlues.git MobileGlues dev-es
clone_module https://github.com/libsdl-org/SDL.git app_pojavlauncher/src/main/jni/SDL main
clone_module https://github.com/libsdl-org/sdl2-compat.git app_pojavlauncher/src/main/jni/sdl2-compat main
clone_module https://github.com/AngelAuraMC/MioLibPatcher.git MioLibPatcher
clone_module https://github.com/alexytomi/androidnsbypass.git androidnsbypass
chmod +x gradlew
if [[ ! -d "app_pojavlauncher/src/main/assets/components/jre" ]] || [[ -z "$(find app_pojavlauncher/src/main/assets/components/jre -type f -print -quit 2>/dev/null)" ]]; then
  echo "[WARN] No bundled Java runtime detected. The APK may build, but Minecraft will not launch until a compatible runtime is installed."
fi
./gradlew :app_pojavlauncher:assembleDebug
