#!/bin/sh
# Registers two users in a running service, through its API: an operator (id 1) and a customer (id 1000). Then, as that
# operator, it registers a merchant. What already exists is skipped, so it can be run again: a user because its id is
# taken, the merchant because the script always sends the same Idempotency-Key.
#   ./scripts/load-prod-users.sh <host>
# host is the IP or the name of the machine where the service runs, like 203.0.113.10 or localhost. The script calls
# http://<host>:8080/loan-app (the default port, and PROJECT_CONTEXT_PATH in .env).
#
# Being an operator does not come from this script: user 1 is the operator that application.properties lists
# (app.authorization.operator-ids). If the service sets APP_AUTHORIZATION_OPERATOR_IDS, that list must include 1, or the
# merchant is refused (403). See specs/IMPORTANT_NOTES.md.
# POST /v1/users has no authorization: run this only from where the service lets the login application in.
set -eu

if [ "$#" -ne 1 ]; then
    echo "Usage: $0 <host>   (the IP or the name of the service, like localhost)" >&2
    exit 1
fi
BASE_URL="http://$1:8080/loan-app"
REPLY="$(mktemp)"
trap 'rm -f "$REPLY"' EXIT

# register <id> <firstName> <lastName> <age> <email>
register() {
    status="$(curl -sS -o "$REPLY" -w '%{http_code}' -X POST "$BASE_URL/v1/users" \
        -H 'Content-Type: application/json' \
        -d "{\"id\":$1,\"firstName\":\"$2\",\"lastName\":\"$3\",\"age\":$4,\"email\":\"$5\"}")"
    case "$status" in
        201) echo "user $1 ($5): registered" ;;
        409) echo "user $1 ($5): already registered, skipped" ;;
        *)
            echo "user $1 ($5): unexpected answer $status" >&2
            cat "$REPLY" >&2
            exit 1
            ;;
    esac
}

# The operator.
register 1 Carlos Mendoza 35 carlos.mendoza@example.com
# The customer.
register 1000 Lucía Fernández 29 lucia.fernandez@example.com

# register_merchant <name> <idempotencyKey>: as operator 1. Two merchants can have the same name, so the key is what
# stops a second run from registering it again.
register_merchant() {
    status="$(curl -sS -o "$REPLY" -w '%{http_code}' -X POST "$BASE_URL/v1/merchants" \
        -H 'Content-Type: application/json' -H 'Requesting-User-Id: 1' -H "Idempotency-Key: $2" \
        -d "{\"name\":\"$1\"}")"
    case "$status" in
        201) echo "merchant $1: registered" ;;
        409) echo "merchant $1: already registered, skipped" ;;
        *)
            echo "merchant $1: unexpected answer $status" >&2
            cat "$REPLY" >&2
            exit 1
            ;;
    esac
}

register_merchant "Book Store" load-prod-users-merchant-book-store
