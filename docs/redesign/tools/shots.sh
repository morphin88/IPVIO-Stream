#!/usr/bin/env bash
# Pictures of the real app code (Roborazzi on Robolectric) from a throwaway copy; the project itself stays untouched.
# Usage: docs/redesign/tools/shots.sh OUT.png 'TestPattern [TestPattern]' shot [shot ...]
#   e.g. docs/redesign/tools/shots.sh /tmp/a.png '*ShotMovieTest *AppHomeTest' m0 m3 home0 home1
# Extra test files: put *.kt into $SHOT_DIR/extra. Single pictures: $SHOT_DIR/copy/app/build/shots/<shot>.png
set -euo pipefail
R=$(git rev-parse --show-toplevel); D=${SHOT_DIR:-/tmp/ipvio-shots}; S=$D/copy; export ANDROID_HOME=${ANDROID_HOME:-/opt/android-sdk}
out=$(realpath -m "$1"); pat=$2; shift 2
mkdir -p "$S/app" "$D/extra"; cd "$R"
for f in build.gradle.kts settings.gradle.kts gradle.properties gradlew gradle; do rm -rf "${S:?}/$f"; cp -r "$f" "$S/$f"; done
rm -rf "$S/app/src" "$S/shot-art"; cp -r app/src "$S/app/src"; cp -r docs/redesign/tools/art "$S/shot-art"
find app -maxdepth 1 -type f -exec cp {} "$S/app/" \;
T=$S/app/src/test/java/com/ipvio/stream; rm -rf "$S/app/src/test"; mkdir -p "$T"
for f in docs/redesign/tools/*.kt.txt; do cp "$f" "$T/$(basename "$f" .txt)"; done
find "$D/extra" -name '*.kt' -exec cp {} "$T/" \;
S="$S" python3 - <<'P'
import os
S=os.environ['S']; M='https://maven-central.storage-download.googleapis.com/maven2'
def ed(f,*rs):
    s=open(f'{S}/{f}').read()
    for a,b in rs:
        assert a in s,(f,a); s=s.replace(a,b)
    open(f'{S}/{f}','w').write(s)
ed('settings.gradle.kts',('mavenCentral()',f'maven("{M}")'))
b=open(f'{S}/app/build.gradle.kts').read()
i=b.index('\nandroid {')+len('\nandroid {'); b=b[:i]+'\n    testOptions { unitTests { isIncludeAndroidResources = true; all { it.systemProperty("robolectric.dependency.repo.url", "'+M+'"); it.systemProperty("roborazzi.test.record", "true"); it.maxHeapSize = "3g"; it.setForkEvery(1); it.maxParallelForks = 3 } } }'+b[i:]
i=b.index('\ndependencies {')+len('\ndependencies {'); b=b[:i]+'''
    testImplementation("org.robolectric:robolectric:4.19-beta-1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.82.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.82.0")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")'''+b[i:]
open(f'{S}/app/build.gradle.kts','w').write(b)
ed('app/src/main/java/com/ipvio/stream/MainActivity.kt',
 ('mutableStateOf(PlaylistStore.savedUrl(ctx) == null || resumeAdd)','mutableStateOf(!DemoMode.active && (PlaylistStore.savedUrl(ctx) == null || resumeAdd))'),
 ('var tab by remember { mutableStateOf(SettingsLogic','var tab by remember { mutableStateOf(System.getProperty("shot.tab")?.toInt() ?: SettingsLogic'))
# cast and similar titles need TMDB; the test turns it on and fills the caches itself
ed('app/src/main/java/com/ipvio/stream/Meta.kt',('fun enabled() = !DemoMode.active','fun enabled() = System.getProperty("shot.tmdb") != null || !DemoMode.active'))
# a bright picture in the player: only drawn when the test asks for it
ed('app/src/main/java/com/ipvio/stream/PlayerScreen.kt',('        // ---------------------------------------------------------------- Messages\n','        if (System.getProperty("shot.picture") == "white") Box(Modifier.fillMaxSize().background(Color.White))\n'))
P
args=(); set -f; for p in $pat; do args+=(--tests "$p"); done; set +f
cd "$S"; rm -rf app/build/shots; rc=0; timeout "${SHOT_TIMEOUT:-400}" ./gradlew testDebugUnitTest "${args[@]}" -q > "$D/shots.log" 2>&1 || rc=$?
grep -E '^e:|FAILED|Exception|Error|SHOT' "$D/shots.log" | head -15 || true
if [ $# -gt 0 ]; then python3 -c 'import PIL' 2>/dev/null || pip install -q pillow; python3 - "$out" "$@" <<'P'
import sys,os
from PIL import Image
ok=[n for n in sys.argv[2:] if os.path.exists(f'app/build/shots/{n}.png')]
print('order:',*ok,'| missing:',*[n for n in sys.argv[2:] if n not in ok])
if not ok: sys.exit(1)
im=[Image.open(f'app/build/shots/{n}.png').convert('RGB') for n in ok]
im=[i.resize((960,960*i.height//i.width)) for i in im]; h=max(i.height for i in im)+10
c=Image.new('RGB',(1930,h*((len(im)+1)//2)),'#777')
for k,x in enumerate(im): c.paste(x,((k%2)*970,(k//2)*h))
c.save(sys.argv[1])
P
echo "sheet: $out"; fi
[ $rc -eq 124 ] && echo "timed out: see $D/shots.log"
exit $rc
