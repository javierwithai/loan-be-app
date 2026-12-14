#!/bin/sh
# Loads the four example payment plans of specs/ROADMAP.md (feature 1) into a running service, through its API, as an
# operator. A plan that already exists is skipped, so it can be run again.
#   ./scripts/load-example-plans.sh [base-url]
# base-url defaults to http://localhost:8080/loan-app (the local profile, README.md). OPERATOR_ID defaults to 1, the
# operator the local profile lists (app.authorization.operator-ids).
set -eu

BASE_URL="${1:-http://localhost:8080/loan-app}"
OPERATOR_ID="${OPERATOR_ID:-1}"
REPLY="$(mktemp)"
trap 'rm -f "$REPLY"' EXIT

# create <code> <name> <installments> <frequency> <aprBasisPoints> <minAmount> <maxAmount>
create() {
    status="$(curl -sS -o "$REPLY" -w '%{http_code}' -X POST "$BASE_URL/v1/payment-plans" \
        -H 'Content-Type: application/json' -H "Requesting-Operator-Id: $OPERATOR_ID" \
        -d "{\"code\":\"$1\",\"name\":\"$2\",\"installments\":$3,\"frequency\":\"$4\",\"aprBasisPoints\":$5,\"minAmount\":$6,\"maxAmount\":$7}")"
    case "$status" in
        201) echo "$1: created" ;;
        409) echo "$1: already exists, skipped" ;;
        *)
            echo "$1: unexpected answer $status" >&2
            cat "$REPLY" >&2
            exit 1
            ;;
    esac
}

create PAY_IN_4 "Pay in 4" 4 BIWEEKLY 0 5000 100000
create MONTHS_3 "3 months" 3 MONTHLY 0 10000 200000
create MONTHS_6 "6 months" 6 MONTHLY 1500 20000 500000
create MONTHS_12 "12 months" 12 MONTHLY 3000 50000 1000000
