#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 || ! ${1:-} =~ ^[a-zA-Z0-9_][a-zA-Z0-9_.-]{0,127}$ ]]; then
  printf 'Usage: bash %s <version-tag> (example: 1.0.2)\n' "${0##*/}" >&2
  exit 1
fi

project_root="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
platforms="${PLATFORMS:-linux/amd64,linux/arm64}"
image="${IMAGE_REPOSITORY:-ghcr.io/sandeshyele2000/split-wise}:$1"

build_args=(
  --platform "$platforms"
  --file "$project_root/Dockerfile"
  --tag "$image"
)
if [[ -n "${SOURCE_URL:-}" ]]; then
  build_args+=(--label "org.opencontainers.image.source=$SOURCE_URL")
fi

printf 'Building and pushing %s for %s\n' "$image" "$platforms"
docker buildx build "${build_args[@]}" --push "$project_root"
printf 'Published %s\n' "$image"
