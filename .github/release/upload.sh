#!/usr/bin/env bash
set -euo pipefail
portal=https://central.sonatype.com/api/v1/publisher
token=$(printf '%s:%s' "${CENTRAL_USERNAME:?Missing username}" "${CENTRAL_PASSWORD:?Missing password}" | base64 -w 0)
unset CENTRAL_USERNAME CENTRAL_PASSWORD

central_request() {
  printf 'Authorization: Bearer %s\n' "$token" |
    curl --silent --show-error --fail --max-time 300 --request POST --header @- "$@"
}

# Do not auto-retry an upload. A timeout may already have created a deployment.
id=$(central_request --form bundle=@central-bundle.zip "$portal/upload?publishingType=AUTOMATIC")
[[ "$id" =~ ^[0-9a-fA-F-]{36}$ ]] || { echo "Missing deployment ID"; exit 1; }
echo "Maven Central deployment $id"
for ((attempt=0; attempt<120; attempt++)); do
  result=$(central_request --retry 3 "$portal/status?id=$id")
  state=$(jq -er .deploymentState <<< "$result")
  case "$state" in
    PUBLISHED) exit 0 ;;
    FAILED) jq .errors <<< "$result"; exit 1 ;;
    PENDING|VALIDATING|VALIDATED|PUBLISHING) sleep 10 ;;
    *) echo "Unexpected deployment state"; exit 1 ;;
  esac
done
echo "Check deployment $id in the Central Portal before retrying"
exit 1
