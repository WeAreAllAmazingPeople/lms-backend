#!/usr/bin/env bash
# Shows the logs of our backend on AWS (ECS Express Mode, Fargate), with the access key of the team.
# The key may only read the logs of our own service: it cannot change or delete anything there.
#
#   bash .devcontainer/aws-logs.sh                 # the last hour, then follow new lines (Ctrl+C to stop)
#   bash .devcontainer/aws-logs.sh 30m             # the same, from 30 minutes ago (also 2h, 1d, ...)
#   bash .devcontainer/aws-logs.sh errors [1d]     # only lines with ERROR or Exception, no follow
#   bash .devcontainer/aws-logs.sh stopped         # why did the last containers stop (crash, health check, memory)?
set -euo pipefail

SERVICE=fodfin-winx                     # name of the ECS service, as in .github/workflows/deploy-backend.yml
CLUSTER=default
export AWS_REGION=${AWS_REGION:-eu-west-3}
export AWS_PAGER=""

usage() { sed -n '2,8p' "$0" | sed 's/^# \{0,1\}//'; }

if [ "${1:-}" = "help" ] || [ "${1:-}" = "-h" ] || [ "${1:-}" = "--help" ]; then usage; exit 0; fi

if [ -z "${AWS_ACCESS_KEY_ID:-}" ] || [ -z "${AWS_SECRET_ACCESS_KEY:-}" ]; then
  cat <<'MSG'
No AWS access key in this codespace.
Ask a repository admin to add AWS_ACCESS_KEY_ID and AWS_SECRET_ACCESS_KEY as repository Codespaces secrets:
  Settings → Secrets and variables → Codespaces → New repository secret
Same values as the secrets of the GitHub environment prod (the access key of the team). Then rebuild the codespace:
  Ctrl+Shift+P → "Codespaces: Rebuild Container"
MSG
  exit 1
fi

log_group() {
  local groups
  groups=$(aws logs describe-log-groups \
    --query "logGroups[?contains(logGroupName, '$SERVICE')].logGroupName" --output text)
  if [ -z "$groups" ] || [ "$groups" = "None" ]; then
    echo "No log group for $SERVICE yet: has Deploy backend (PROD) run at least once?" >&2
    exit 1
  fi
  # Several log groups (e.g. after the service was recreated): take the last one
  echo "$groups" | tr '\t' '\n' | tail -n 1
}

case "${1:-}" in
  stopped)
    tasks=$(aws ecs list-tasks --cluster "$CLUSTER" --service-name "$SERVICE" --desired-status STOPPED \
      --query 'taskArns' --output text)
    if [ -z "$tasks" ] || [ "$tasks" = "None" ]; then
      echo "No stopped containers of $SERVICE (AWS keeps them for about an hour)."
      exit 0
    fi
    # shellcheck disable=SC2086
    aws ecs describe-tasks --cluster "$CLUSTER" --tasks $tasks \
      --query 'tasks[].{stopped:stoppedAt, reason:stoppedReason, container:containers[0].reason, exitCode:containers[0].exitCode}' \
      --output table
    ;;
  errors)
    group=$(log_group)
    echo "Errors in $group since ${2:-1h} ago:"
    aws logs tail "$group" --since "${2:-1h}" --format short --filter-pattern '?ERROR ?Exception'
    ;;
  ""|[0-9]*)
    group=$(log_group)
    echo "Logs of $group since ${1:-1h} ago, following new lines (Ctrl+C to stop):"
    aws logs tail "$group" --since "${1:-1h}" --format short --follow
    ;;
  *)
    usage
    exit 1
    ;;
esac
