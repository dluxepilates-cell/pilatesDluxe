#!/bin/bash
# ============================================================================
# PILATES D'LUXE — local development launcher
# ============================================================================
# Usage:
#   ./dev.sh all        # start Postgres + backend + frontend (one command)
#   ./dev.sh db         # start/ensure local PostgreSQL only
#   ./dev.sh backend    # start Spring Boot API on :8080
#   ./dev.sh frontend   # start Vite dev server on :5173
#   ./dev.sh status     # show what is running
#   ./dev.sh stop       # stop backend + frontend
#   ./dev.sh stop all   # also stop PostgreSQL
#
# Tool resolution order (first match wins):
#   Java:   PATH -> $JAVA_HOME -> /Library/Java/JavaVirtualMachines -> $TOOLS_DIR
#   Maven:  PATH -> $TOOLS_DIR
#   Node:   PATH (must be >= 18) -> newest ~/.nvm/versions/node/*
#   Postgres binary + data dir: $TOOLS_DIR (downloaded once), or override with
#           PILATES_PG_BIN and PILATES_PGDATA.
# ============================================================================
set -uo pipefail

REPO_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKEND_DIR="$REPO_DIR/backend"
FRONTEND_DIR="$REPO_DIR/frontend"
LOG_DIR="$REPO_DIR/.dev-logs"
JAR_NAME="pilates-dluxe-backend-1.0.0.jar"

# CHANGE: toolchain dir used by this machine's setup (downloaded once, outside the repo)
TOOLS_DIR="${PILATES_TOOLS_DIR:-$HOME/.zcode/workspace/draft-5e90ec30-637d-4975-88c0-db1b73e9d079/tools}"
PG_BIN="${PILATES_PG_BIN:-$TOOLS_DIR/pg/bin}"
PGDATA="${PILATES_PGDATA:-$TOOLS_DIR/../pgdata}"

green() { printf "\033[32m%s\033[0m\n" "$1"; }
red()   { printf "\033[31m%s\033[0m\n" "$1"; }
info()  { printf "\033[36m%s\033[0m\n" "$1"; }

# ---------------------------------------------------------------- tool discovery
find_java() {
  # CHANGE: /usr/bin/java on macOS is an "install Java" stub - validate each candidate actually runs
  local candidate jdk
  for candidate in "$(command -v java 2>/dev/null)" "${JAVA_HOME:-}/bin/java" \
                   /Library/Java/JavaVirtualMachines/*/Contents/Home/bin/java \
                   "$TOOLS_DIR"/jdk-*/Contents/Home/bin/java; do
    [ -x "$candidate" ] || continue
    if "$candidate" -version >/dev/null 2>&1; then echo "$candidate"; return; fi
  done
  echo ""
}

find_maven() {
  if command -v mvn >/dev/null 2>&1; then echo "mvn"; return; fi
  local mvn_dir
  mvn_dir=$(ls -d "$TOOLS_DIR"/apache-maven-*/bin 2>/dev/null | sort -V | tail -1)
  if [ -n "$mvn_dir" ]; then echo "$mvn_dir/mvn"; return; fi
  echo ""
}

find_node() {
  # CHANGE: macOS default node can be ancient (v12) - Vite 6 needs >= 18, so fall back to nvm versions
  if command -v node >/dev/null 2>&1; then
    local major
    major=$(node -v | sed 's/^v//' | cut -d. -f1)
    if [ "$major" -ge 18 ] 2>/dev/null; then echo "$(command -v node)"; return; fi
  fi
  local best
  best=$(ls -d "$HOME/.nvm/versions/node"/* 2>/dev/null | sort -V | tail -1)
  if [ -n "$best" ] && [ -x "$best/bin/node" ]; then echo "$best/bin/node"; return; fi
  echo ""
}

ensure_postgres() {
  mkdir -p "$LOG_DIR"
  if ! [ -x "$PG_BIN/pg_ctl" ]; then
    red "PostgreSQL binaries not found at $PG_BIN"
    info "Install PostgreSQL (e.g. 'brew install postgresql@16') or run it via Docker:"
    info "  docker run --name pilates-pg -e POSTGRES_USER=pilates -e POSTGRES_PASSWORD=pilates \\"
    info "    -e POSTGRES_DB=pilates_dluxe -p 5432:5432 -d postgres:16"
    return 1
  fi
  if nc -z localhost 5432 2>/dev/null; then
    green "PostgreSQL already running on :5432"
    return 0
  fi
  # CHANGE: one-time cluster init + database creation so a fresh machine self-heals
  if [ ! -d "$PGDATA" ]; then
    info "Initialising PostgreSQL cluster at $PGDATA ..."
    "$PG_BIN/initdb" -D "$PGDATA" -U pilates --auth=trust -E UTF8 >"$LOG_DIR/initdb.log" 2>&1
    echo "CREATE DATABASE pilates_dluxe;" | "$PG_BIN/postgres" --single -D "$PGDATA" postgres >/dev/null 2>&1
  fi
  "$PG_BIN/pg_ctl" -D "$PGDATA" -l "$LOG_DIR/postgres.log" -o "-p 5432" start >/dev/null
  sleep 2
  if nc -z localhost 5432 2>/dev/null; then
    green "PostgreSQL started on :5432 (db: pilates_dluxe, user: pilates)"
  else
    red "PostgreSQL failed to start - see $LOG_DIR/postgres.log"
    return 1
  fi
}

start_backend() {
  mkdir -p "$LOG_DIR"
  local java_bin
  java_bin=$(find_java)
  [ -z "$java_bin" ] && { red "Java 21 not found (set JAVA_HOME or install Temurin 21)"; return 1; }
  if [ ! -f "$BACKEND_DIR/target/$JAR_NAME" ]; then
    info "Building backend jar (first run takes a few minutes) ..."
    local mvn_bin
    mvn_bin=$(find_maven)
    [ -z "$mvn_bin" ] && { red "Maven not found (install maven 3.9+)"; return 1; }
    (cd "$BACKEND_DIR" && "$mvn_bin" -q -B -DskipTests package) || { red "Backend build failed"; return 1; }
  fi
  # CHANGE: application.yml defaults point at localhost:5432/pilates_dluxe - no env vars needed locally
  nohup "$java_bin" -jar "$BACKEND_DIR/target/$JAR_NAME" >"$LOG_DIR/backend.log" 2>&1 &
  info "Waiting for backend on :8080 ..."
  for _ in $(seq 1 40); do
    curl -s --max-time 2 http://localhost:8080/api/actuator/health 2>/dev/null | grep -q UP && {
      green "Backend UP -> http://localhost:8080/api  (Swagger: /api/swagger-ui.html)"
      return 0
    }
    sleep 1
  done
  red "Backend failed to start - see $LOG_DIR/backend.log"
  return 1
}

start_frontend() {
  mkdir -p "$LOG_DIR"
  local node_bin
  node_bin=$(find_node)
  [ -z "$node_bin" ] && { red "Node >= 18 not found (install nvm + 'nvm install 20')"; return 1; }
  export PATH="$(dirname "$node_bin"):$PATH"
  if [ ! -d "$FRONTEND_DIR/node_modules" ]; then
    info "Installing frontend dependencies (npm install) ..."
    (cd "$FRONTEND_DIR" && npm install --no-fund --no-audit) || { red "npm install failed"; return 1; }
  fi
  nohup npm --prefix "$FRONTEND_DIR" run dev >"$LOG_DIR/frontend.log" 2>&1 &
  info "Waiting for Vite on :5173 ..."
  for _ in $(seq 1 30); do
    curl -s --max-time 2 -o /dev/null http://localhost:5173/ && {
      green "Frontend UP -> http://localhost:5173"
      return 0
    }
    sleep 1
  done
  red "Frontend failed to start - see $LOG_DIR/frontend.log"
  return 1
}

stop_servers() {
  pkill -f "$JAR_NAME" 2>/dev/null && green "Backend stopped" || info "Backend was not running"
  pkill -f "pilates-dluxe/frontend" 2>/dev/null && green "Frontend stopped" || info "Frontend was not running"
}

status_report() {
  nc -z localhost 5432 2>/dev/null && green "PostgreSQL :5432  RUNNING" || red   "PostgreSQL :5432  stopped"
  curl -s --max-time 2 http://localhost:8080/api/actuator/health 2>/dev/null | grep -q UP \
    && green "Backend    :8080  UP" || red "Backend    :8080  stopped"
  curl -s --max-time 2 -o /dev/null http://localhost:5173/ 2>/dev/null \
    && green "Frontend   :5173  RUNNING" || red "Frontend   :5173  stopped"
}

case "${1:-all}" in
  all)
    ensure_postgres && start_backend && start_frontend
    echo ""
    info "Open http://localhost:5173  |  Admin: admin@pilatesdluxe.in / Admin@12345 (see README)"
    ;;
  db)       ensure_postgres ;;
  backend)  start_backend ;;
  frontend) start_frontend ;;
  status)   status_report ;;
  stop)
    stop_servers
    [ "${2:-}" = "all" ] && { "$PG_BIN/pg_ctl" -D "$PGDATA" stop >/dev/null 2>&1 && green "PostgreSQL stopped" || info "PostgreSQL was not running"; }
    ;;
  *)
    echo "Usage: ./dev.sh [all|db|backend|frontend|status|stop]"
    ;;
esac
