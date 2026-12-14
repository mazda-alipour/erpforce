#!/usr/bin/env bash
# Generates (and optionally installs) the systemd timers for ops/periodic.
#
#   scripts/install-periodic.sh            → write deploy/systemd/*.service|timer, print next steps
#   sudo scripts/install-periodic.sh --install → copy to /etc/systemd/system and enable
#
# Prefer timers over crontab: they keep a run log, catch up after downtime and
# never overlap (the tasks also take their own lock in ops/periodic/common.py).
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
UNIT_DIR="$ROOT/deploy/systemd"
mkdir -p "$UNIT_DIR"
PYTHON="$(command -v python3)"

declare -A SCHEDULE=(
  [publish_scheduled]="*:*:00"
  [search_sync]="*:0/15"
  [dns_sync]="hourly"
  [sitemap_ping]="*-*-* 04:00:00"
  [tls_watch]="*-*-* 05:00:00"
  [backup_watch]="*-*-* 06:00:00"
)

for task in "${!SCHEDULE[@]}"; do
  unit="erp-${task}"
  cat > "$UNIT_DIR/$unit.service" <<EOF
[Unit]
Description=ERP periodic task: $task
After=network-online.target docker.service

[Service]
Type=oneshot
WorkingDirectory=$ROOT
ExecStart=$PYTHON -m ops.periodic.run_all $task
EOF
  cat > "$UNIT_DIR/$unit.timer" <<EOF
[Unit]
Description=Schedule for ERP task $task

[Timer]
OnCalendar=${SCHEDULE[$task]}
Persistent=true
AccuracySec=30s

[Install]
WantedBy=timers.target
EOF
  echo "wrote $UNIT_DIR/$unit.{service,timer}"
done

if [[ "${1:-}" == "--install" ]]; then
  install -m 0644 "$UNIT_DIR"/*.service "$UNIT_DIR"/*.timer /etc/systemd/system/
  systemctl daemon-reload
  for task in "${!SCHEDULE[@]}"; do systemctl enable --now "erp-${task}.timer"; done
  systemctl list-timers 'erp-*' --no-pager
else
  echo
  echo "Install with:"
  echo "  sudo cp $UNIT_DIR/*.service $UNIT_DIR/*.timer /etc/systemd/system/"
  echo "  sudo systemctl daemon-reload && sudo systemctl enable --now erp-*.timer"
  echo "or add to crontab:"
  echo "  */1 * * * * cd $ROOT && python3 -m ops.periodic.run_all publish_scheduled"
  echo "  */15 * * * * cd $ROOT && python3 -m ops.periodic.run_all search_sync"
  echo "  7 * * * * cd $ROOT && python3 -m ops.periodic.run_all dns_sync"
  echo "  0 4 * * * cd $ROOT && python3 -m ops.periodic.run_all sitemap_ping"
  echo "  0 5 * * * cd $ROOT && python3 -m ops.periodic.run_all tls_watch"
  echo "  0 6 * * * cd $ROOT && python3 -m ops.periodic.run_all backup_watch"
fi
