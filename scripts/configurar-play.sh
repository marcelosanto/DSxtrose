#!/usr/bin/env bash
# Executar uma vez no Linux autenticado em gh e gcloud. Não cria chaves JSON.
set -euo pipefail
project=${1:?Informe o ID do projeto Google Cloud da Capixaba}
[[ "$project" =~ ^[a-z][a-z0-9-]{4,28}[a-z0-9]$ ]] || exit 1
repo=marcelosanto/DSxtrose
for tool in gh gcloud; do
    command -v "$tool" >/dev/null || { echo "Instale $tool e autentique a conta." >&2; exit 1; }
done
gh auth status --hostname github.com >/dev/null
id=$(gh api "repos/$repo" --jq '.id')
owner=$(gh api "repos/$repo" --jq '.owner.id')
branch=$(gh api "repos/$repo" --jq '.default_branch')
[[ "$id" =~ ^[0-9]+$ && "$owner" =~ ^[0-9]+$ && "$branch" =~ ^[a-zA-Z0-9._/-]+$ ]] || exit 1
cloud() { gcloud --project="$project" "$@"; }
number=$(cloud projects describe "$project" --format='value(projectNumber)')
[[ "$number" =~ ^[0-9]+$ ]] || exit 1
account="dsxtrose-play@$project.iam.gserviceaccount.com"
pool=dsxtrose-github
provider="projects/$number/locations/global/workloadIdentityPools/$pool/providers/actions"
cloud services enable androidpublisher.googleapis.com iamcredentials.googleapis.com iam.googleapis.com sts.googleapis.com
cloud iam service-accounts describe "$account" >/dev/null 2>&1 ||
    cloud iam service-accounts create dsxtrose-play --display-name='DSxtrose teste interno'
wif() { cloud iam workload-identity-pools "$@"; }
wif describe "$pool" --location=global >/dev/null 2>&1 ||
    wif create "$pool" --location=global --display-name='DSxtrose GitHub'
condition="assertion.repository_id == '$id' && assertion.repository_owner_id == '$owner' && assertion.environment == 'play-interno' && assertion.workflow_ref.startsWith('$repo/.github/workflows/android.yml@') && (assertion.ref.startsWith('refs/tags/v') || assertion.ref == 'refs/heads/$branch')"
args=(actions --location=global --workload-identity-pool="$pool")
if wif providers describe "${args[@]}" >/dev/null 2>&1; then
    existing=$(wif providers describe "${args[@]}" --format='value(attributeCondition)')
    [[ "$existing" == "$condition" ]] || { echo 'Provedor existente com condições diferentes. Confira antes de continuar.' >&2; exit 1; }
else
    wif providers create-oidc "${args[@]}" --issuer-uri=https://token.actions.githubusercontent.com \
        --attribute-mapping='google.subject=assertion.sub,attribute.repository_id=assertion.repository_id' \
        --attribute-condition="$condition"
fi
cloud iam service-accounts add-iam-policy-binding "$account" \
    --role=roles/iam.workloadIdentityUser \
    --member="principalSet://iam.googleapis.com/projects/$number/locations/global/workloadIdentityPools/$pool/attribute.repository_id/$id" >/dev/null
gh api "repos/$repo/environments/play-interno" >/dev/null 2>&1 ||
    gh api -X PUT "repos/$repo/environments/play-interno" >/dev/null
gh variable set PLAY_WIF_PROVIDER --repo "$repo" --env play-interno --body "$provider"
gh variable set PLAY_SERVICE_ACCOUNT --repo "$repo" --env play-interno --body "$account"
echo "Na Play Console, conceda a $account acesso ao DSxtrose para visualizar o app e gerenciar versões de teste."
