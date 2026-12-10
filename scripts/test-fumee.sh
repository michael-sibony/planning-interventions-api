#!/usr/bin/env sh
# Parcours de bout en bout contre une instance démarrée (par défaut http://localhost:8080) :
# création d'un technicien et de deux interventions, affectation, refus du chevauchement.
set -eu

BASE="${1:-http://localhost:8080}"
API="$BASE/api"
JSON="Content-Type: application/json"

TECH=$(curl -sf -X POST "$API/techniciens" -H "$JSON" \
  -d '{"nom": "Technicien Sud", "matricule": "TECH-900", "competences": ["plomberie"]}' | jq -r .id)

creer_intervention() {
  curl -sf -X POST "$API/interventions" -H "$JSON" -d "{
    \"titre\": \"Fuite sur colonne d'eau\", \"adresse\": \"1 rue Haute\",
    \"debut\": \"$1\", \"fin\": \"$2\", \"competenceRequise\": \"plomberie\"}" | jq -r .id
}
MATIN=$(creer_intervention 2026-12-14T08:00:00Z 2026-12-14T10:00:00Z)
CONFLIT=$(creer_intervention 2026-12-14T09:00:00Z 2026-12-14T11:00:00Z)

curl -sf -X PUT "$API/interventions/$MATIN/affectation" -H "$JSON" -d "{\"technicienId\": \"$TECH\"}" \
  | jq -e '.statut == "PLANIFIEE"' > /dev/null

CODE=$(curl -s -o /tmp/conflit.json -w '%{http_code}' -X PUT "$API/interventions/$CONFLIT/affectation" \
  -H "$JSON" -d "{\"technicienId\": \"$TECH\"}")
test "$CODE" = "409"
jq -e '.code == "chevauchement"' /tmp/conflit.json > /dev/null

curl -sf "$BASE/actuator/health" | jq -e '.status == "UP"' > /dev/null
curl -sf "$BASE/v3/api-docs" | jq -e '.paths | has("/api/interventions/{id}/affectation")' > /dev/null
curl -sf "$BASE/actuator/prometheus" | grep -q '^http_server_requests_seconds_count'

echo "Test de fumée réussi : affectation acceptée puis chevauchement refusé (409)."
