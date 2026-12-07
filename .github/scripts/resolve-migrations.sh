#!/usr/bin/env bash
# Renumbers Flyway migrations added to the branch so they do not conflict with base branch
# Usage: .github/scripts/resolve-migrations.sh [base-branch-ref] (default: origin/master)

set -euo pipefail

BASE="${1:-origin/master}"
DIR="src/main/resources/db/migration"

version_of() {
  basename "$1" | sed -E 's/^V([0-9]+)__.*/\1/'
}

# finds the highest migration on base branch
base_max=$(
  git ls-tree --name-only "$BASE" "$DIR/" |
    while IFS= read -r f; do
      version_of "$f"
    done |
    sort -n |
    tail -1
)
base_max=${base_max:-0}

# gets all migrations added by this branch, sorted by version number
added=()

while IFS= read -r f; do
  [[ -n "$f" ]] && added+=("$f")
done < <(
  git diff --name-only --diff-filter=A "$BASE"...HEAD -- "$DIR" |
    while IFS= read -r f; do
      printf '%s\t%s\n' "$(version_of "$f")" "$f"
    done |
    sort -n -k1,1 |
    cut -f2-
)

next=$((base_max + 1))

# renumber migrations that conflict with base branch if needed
for f in "${added[@]}"; do
  v=$(version_of "$f")

  if (( v < next )); then
    filename=$(basename "$f")
    description=$(printf '%s' "$filename" | sed -E 's/^V[0-9]+__//')
    new="$DIR/V${next}__${description}"

    echo "renumber: $(basename "$f") -> $(basename "$new")"

    git mv "$f" "$new"

    next=$((next + 1))
  else
    next=$((v + 1))
  fi
done
