#!/usr/bin/env bash
# Records a demo video of the tests on a virtual display (Xvfb + xfwm4 + ffmpeg x11grab), no real screen needed.
# The browser, the Forms stand-in and the step panel are placed on one 1920x1080 screen:
#   browser (top left, 1280x740, the shop hides parts of its page when narrower) and the Forms stand-in (top right,
#   1000x700) overlap a little, the app that is active in the current step is raised; the step list is the bottom strip
#
#   scripts/record-demo.sh hero                       DSK-01 (the long cross-app flow)
#   scripts/record-demo.sh hero+shop                  OFB-01 and then DSK-01
#   scripts/record-demo.sh full                       the whole suite
#   scripts/record-demo.sh failure                    DSK-04, the test that fails on purpose
#   scripts/record-demo.sh report [ok|failure]        tour through the Allure report built from the last run
#
# Options (env): OUT_DIR (default ./videos), SLOWMO_MS (400), STEP_PAUSE_MS (1200), DISPLAY_NUM (99),
#                SCREEN (1920x1080), CRF (26), RESET_OFBIZ (1 = reset the local OFBiz database first)
# Needs: Xvfb, xfwm4, wmctrl, ffmpeg, a running local OFBiz (the script starts one if it is not up).
set -euo pipefail
cd "$(dirname "$0")/.."

MODE="${1:-hero}"
TOUR_KIND="${2:-ok}"
OUT_DIR="${OUT_DIR:-$PWD/videos}"
SLOWMO_MS="${SLOWMO_MS:-400}"
STEP_PAUSE_MS="${STEP_PAUSE_MS:-1200}"
DISPLAY_NUM="${DISPLAY_NUM:-99}"
SCREEN="${SCREEN:-1920x1080}"
CRF="${CRF:-26}"
RESET_OFBIZ="${RESET_OFBIZ:-1}"
mkdir -p "${OUT_DIR}"
NAME="demo-${MODE}"
if [ "${MODE}" = report ]; then NAME="${NAME}-${TOUR_KIND}"; fi
OUT="${OUT_DIR}/${NAME}.mp4"

PIDS=()
cleanup() {
  for pid in "${PIDS[@]:-}"; do [ -n "${pid}" ] && kill "${pid}" 2>/dev/null || true; done
}
trap cleanup EXIT

if [ "${RESET_OFBIZ}" = "1" ] && [ "${MODE}" != "report" ]; then
  scripts/reset-ofbiz.sh
else
  scripts/start-ofbiz.sh
fi

# 1. virtual display and a light window manager (windows get a title bar and can be moved)
if [ -e "/tmp/.X11-unix/X${DISPLAY_NUM}" ]; then
  echo "Display :${DISPLAY_NUM} is already in use. Set DISPLAY_NUM to a free number." >&2
  exit 1
fi
Xvfb ":${DISPLAY_NUM}" -screen 0 "${SCREEN}x24" -nolisten tcp >/dev/null 2>&1 &
PIDS+=($!)
export DISPLAY=":${DISPLAY_NUM}"
for _ in $(seq 1 50); do xsetroot -solid "#1d2b3f" 2>/dev/null && break; sleep 0.1; done
xfwm4 --compositor=off >/dev/null 2>&1 &
PIDS+=($!)
sleep 1

# the report tour gets the whole screen for the browser, test runs share it with the Forms window and the step list
BROWSER_GEOM="0,0,0,1280,740"
if [ "${MODE}" = "report" ]; then BROWSER_GEOM="0,0,0,1920,1040"; fi

# 2. window placement: keeps browser windows left, the Forms window top right, the step panel below it
place_windows() {
  set +e   # a failing wmctrl call (window just closed) must not stop the loop
  while true; do
    wmctrl -lx 2>/dev/null | while read -r id _ cls _ title; do
      case "${cls}" in
        *hrom*) wmctrl -i -r "${id}" -b remove,maximized_vert,maximized_horz 2>/dev/null; wmctrl -i -r "${id}" -e "${BROWSER_GEOM}" ;;
        *) case "${title}" in
             "Aplikácie Demo"*) wmctrl -i -r "${id}" -e 0,920,0,1000,700 ;;
             "Demo: priebeh testu"*) wmctrl -i -r "${id}" -e 0,0,800,1920,280 ;;
           esac ;;
      esac
    done
    sleep 0.7
  done
}
place_windows &
PIDS+=($!)

# 3. screen recording
ffmpeg -y -loglevel error -f x11grab -video_size "${SCREEN}" -framerate 30 -i ":${DISPLAY_NUM}" \
  -c:v libx264 -preset veryfast -crf "${CRF}" -pix_fmt yuv420p -movflags +faststart "${OUT}" &
FFMPEG_PID=$!
sleep 1.5

# 4. the run itself
MVN=(./mvnw -B -Ddemo.mode=true -Dheadless=false -Dslowmo.ms="${SLOWMO_MS}" -Ddemo.pause.ms="${STEP_PAUSE_MS}" -Dretries=0)
set +e
case "${MODE}" in
  hero)      "${MVN[@]}" clean test -Dtest=OrderToDeliveryCrossAppTest ;;
  hero+shop) "${MVN[@]}" clean test -Dtest='OrderCrossAppTest,OrderToDeliveryCrossAppTest' ;;
  full)      "${MVN[@]}" clean test ;;
  failure)   "${MVN[@]}" clean test -Dgroups=zamerne-padajuci -DexcludedGroups=none -Dtimeout.assertion.ms=6000 ;;
  report)
    scripts/report.sh >/dev/null
    "${MVN[@]}" -q test-compile exec:java -Dexec.classpathScope=test -Dexec.mainClass=sk.demo.ui.demo.ReportTour \
      -Dexec.args="$PWD/target/allure-report/index.html ${TOUR_KIND}" ;;
  *) echo "Unknown mode: ${MODE}" >&2; kill "${FFMPEG_PID}"; exit 2 ;;
esac
RC=$?
set -e

# 5. let the last frame stay a moment, then close the video cleanly
sleep 2
kill -INT "${FFMPEG_PID}" 2>/dev/null || true
wait "${FFMPEG_PID}" 2>/dev/null || true
# cut the black seconds before the first window appears (Maven start-up)
BLACK_END="$(ffmpeg -i "${OUT}" -vf blackdetect=d=0.5:pix_th=0.05 -an -f null - 2>&1 | grep -o 'black_start:0 black_end:[0-9.]*' | head -1 | sed 's/.*black_end://' || true)"
if [ -n "${BLACK_END}" ]; then
  ffmpeg -y -loglevel error -ss "${BLACK_END}" -i "${OUT}" -c:v libx264 -preset veryfast -crf "${CRF}" -pix_fmt yuv420p -movflags +faststart "${OUT}.trim.mp4" \
    && mv "${OUT}.trim.mp4" "${OUT}"
fi
if [ "${MODE}" = "report" ]; then   # the browser closes at the end of the tour, drop the black tail
  DUR="$(ffprobe -v error -show_entries format=duration -of csv=p=0 "${OUT}")"
  ffmpeg -y -loglevel error -i "${OUT}" -t "$(awk -v d="${DUR}" 'BEGIN{printf "%.1f", d-2.5}')" -c copy "${OUT}.cut.mp4" && mv "${OUT}.cut.mp4" "${OUT}"
fi
echo "Video: ${OUT} ($(du -h "${OUT}" | cut -f1)), maven exit code ${RC}"
exit 0
