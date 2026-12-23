<script setup>
import { getApiAdminBadgesUuid } from '~/services/admin-resource/admin-resource'
import { getApiV2IssuersIssuerUuidBadgesBadgeClassUuidAnalytics } from '~/services/issuer-badge-class-resource/issuer-badge-class-resource'

const route = useRoute()
const organizationId = route.params.id
const badgeId = route.params.badgeId

const recipientsRefreshKey = ref(0)

const { data: payload, status } = useLazyAsyncData('orgBadge-' + badgeId, () => getApiAdminBadgesUuid(badgeId))

const { data: summary, refresh: refreshSummary } = useLazyAsyncData(
    'badgeAnalytics-' + badgeId,
    () => getApiV2IssuersIssuerUuidBadgesBadgeClassUuidAnalytics(organizationId, badgeId),
    { transform: (data) => (data.status === 200 ? data.data : null) },
)

const refreshAll = () => {
    refreshSummary()
    recipientsRefreshKey.value++
}
</script>

<template>
    <div>
        <NuxtLink :to="`/organizations/${organizationId}`" class="link inline-flex items-center gap-1 text-sm mb-6">
            <Icon name="material-symbols:arrow-back" class="text-lg" />
            Volver a la organización
        </NuxtLink>

        <div v-if="status !== 'success'" class="flex flex-col gap-6">
            <div class="card card-pad space-y-3">
                <div class="skeleton h-8 w-1/2"></div>
                <div class="skeleton h-4 w-2/3"></div>
            </div>
            <div class="card overflow-hidden p-6">
                <div v-for="i in 4" :key="i" class="skeleton h-12 rounded-lg mb-3"></div>
            </div>
        </div>

        <div v-else-if="payload?.status !== 200" class="card card-pad empty">
            <p class="text-sm text-ink-soft">No se pudo cargar la información de la credencial.</p>
        </div>

        <template v-else>
            <!-- Badge header with direct Emit & Revoke actions -->
            <div class="card card-pad flex flex-col lg:flex-row gap-6 items-center">
                <div class="rounded-2xl border border-line-strong bg-surface-2 p-2 shrink-0">
                    <img :src="payload.data.jsonPayload.image" :alt="payload.data.name" class="h-24 w-24 rounded-xl object-contain" />
                </div>
                <div class="flex-1 flex flex-col gap-1.5 text-center lg:text-left min-w-0">
                    <h1 class="font-display text-2xl md:text-3xl font-semibold tracking-tight">{{ payload.data.name }}</h1>
                    <NuxtLink :to="`/organizations/${organizationId}`" class="inline-flex items-center gap-1.5 text-sm font-medium text-teal hover:text-teal-strong self-center lg:self-start">
                        <Icon name="material-symbols:domain" class="text-lg" />
                        {{ payload.data.issuer?.name }}
                    </NuxtLink>
                </div>
                <div class="flex flex-wrap items-center justify-center lg:justify-end gap-2 shrink-0">
                    <BadgesEmitBadge :issuer-id="organizationId" :badge-id="badgeId" @emitted="refreshAll" />
                    <BadgesRevokeBadge :issuer-uuid="organizationId" :badge-class-uuid="badgeId" @updated="refreshAll" />
                    <NuxtLink :to="`/badges/${badgeId}`" class="btn btn-outline btn-sm" aria-label="Ver vista pública">
                        <Icon name="material-symbols:visibility" class="text-lg" />
                        Vista pública
                    </NuxtLink>
                </div>
            </div>

            <!-- Analytics -->
            <div v-if="summary" class="mt-6 grid grid-cols-2 lg:grid-cols-4 gap-4">
                <div class="card card-pad flex flex-col gap-1">
                    <span class="text-xs text-ink-soft font-medium">Emitidas</span>
                    <span class="font-display text-3xl font-semibold tabular">{{ summary.issued }}</span>
                </div>
                <div class="card card-pad flex flex-col gap-1">
                    <span class="text-xs text-ink-soft font-medium">Reclamadas</span>
                    <span class="font-display text-3xl font-semibold tabular text-teal">{{ summary.claimed }}</span>
                </div>
                <div class="card card-pad flex flex-col gap-1">
                    <span class="text-xs text-ink-soft font-medium">Pendientes</span>
                    <span class="font-display text-3xl font-semibold tabular text-warning">{{ summary.pending }}</span>
                </div>
                <div class="card card-pad flex flex-col gap-1">
                    <span class="text-xs text-ink-soft font-medium">Revocadas</span>
                    <span class="font-display text-3xl font-semibold tabular text-danger">{{ summary.revoked }}</span>
                </div>
                <div class="card card-pad flex flex-col gap-2 lg:col-span-4">
                    <div class="flex items-center justify-between">
                        <span class="text-sm text-ink-soft font-medium">Tasa de reclamación</span>
                        <span class="text-sm font-semibold tabular">{{ summary.claimRate?.toFixed(1) ?? '0.0' }}%</span>
                    </div>
                    <div class="h-2 rounded-full bg-surface-3 overflow-hidden">
                        <div class="h-full w-full rounded-full bg-teal origin-left transition-transform duration-300"
                            :style="{ transform: `scaleX(${(summary.claimRate ?? 0) / 100})` }"></div>
                    </div>
                </div>
            </div>

            <!-- QR Campaigns -->
            <div class="mt-6">
                <OrganizationsClaimCampaigns :issuer-uuid="organizationId" :badge-class-uuid="badgeId" />
            </div>

            <!-- Recipients -->
            <div class="mt-6">
                <OrganizationsIssuanceRecipients :key="recipientsRefreshKey" :issuer-uuid="organizationId" :badge-class-uuid="badgeId" @updated="refreshSummary" />
            </div>
        </template>
    </div>
</template>
