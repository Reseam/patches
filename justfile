export GRADLE_OPTS := "-Xmx1g"
export RESEAM_BIN := justfile_directory() / "build/engine/reseam"
export RESEAM_BUNDLE_KEY := justfile_directory() / "build/bundle-signing.key"

gradle := "./gradlew --no-daemon -Dorg.gradle.jvmargs=-Xmx1536m"
engine := `sed -n 's/.*id("app.reseam.workspace") version "\(.*\)".*/\1/p' settings.gradle.kts`
notes := "$(grep -q . build/notes.md && echo --notes build/notes.md)"

cli:
    test -x "$RESEAM_BIN" || curl -fsSL --create-dirs -o "$RESEAM_BIN" https://cdn.reseam.app/engine/v{{ engine }}/reseam-linux-x64
    chmod +x "$RESEAM_BIN"

check: cli
    test -f "$RESEAM_BUNDLE_KEY" || "$RESEAM_BIN" bundle keygen --out "$RESEAM_BUNDLE_KEY"
    {{ gradle }} bundle

release tag: cli
    echo "$BUNDLE_SIGNING_KEY_B64" | base64 -d > "$RESEAM_BUNDLE_KEY"
    {{ gradle }} bundle -PreleaseTag={{ tag }}
    # A message below the tag's title replaces the commit list in the release notes.
    git tag --list --format='%(contents:body)' {{ tag }} > build/notes.md
    "$RESEAM_BIN" release patches build/reseam/reseam-patches.reseam --tag {{ tag }} --to s3://reseam-releases/patches \
        --public-url https://api.reseam.app --homepage https://reseam.app --keep 3 --forge-release {{ notes }}
    # The GitHub mirror gets the same files, as a second place to download them from.
    git push "https://x-access-token:$MIRROR_RELEASE_TOKEN@github.com/Reseam/patches.git" refs/tags/{{ tag }}
    GITHUB_SERVER_URL=https://github.com GITHUB_API_URL=https://api.github.com RELEASE_TOKEN="$MIRROR_RELEASE_TOKEN" \
        "$RESEAM_BIN" release files build/reseam --tag {{ tag }} {{ notes }}
    "{{ just_executable() }}" rebuild-website {{ trim_start_match(tag, "v") }}

# The website reads the release when it is built, so the rebuild waits until the API lists it.
rebuild-website version:
    timeout 600 sh -c 'until curl -fsS --compressed https://api.reseam.app/patches.json | grep -F "\"version\":\"{{ version }}\"" > /dev/null; do sleep 15; done'
    curl -fsS -X POST -H "Content-Type: application/json" -H "X-Gitea-Event: push" \
        -d '{"ref": "refs/heads/main", "after": "'"$GITHUB_SHA"'"}' "$DOKPLOY_WEBHOOK"
