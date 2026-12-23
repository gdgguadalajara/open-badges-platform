<script setup lang="ts">
import { getApiV2IssuersIssuerUuidBadgesBadgeClassUuidAssertions } from '~/services/issuer-assertion-resource/issuer-assertion-resource'
import type { AssertionStatus } from '~/models'

const props = defineProps({
    issuerUuid: { type: String, required: true },
    badgeClassUuid: { type: String, required: true },
})
const emit = defineEmits(['updated'])
const toast = useToast()

const { params, setParam } = useParams('badgeAssertions' + props.badgeClassUuid + 'Params', { page: 1, size: 10, sort: 'issuedOn,desc' })
const { data: paginated, status, refresh } = useLazyAsyncData(
    'badgeAssertionsList-' + props.badgeClassUuid,
    () => getApiV2IssuersIssuerUuidBadgesBadgeClassUuidAssertions(props.issuerUuid, props.badgeClassUuid, params.value),
    { transform: (data) => data.data },
)

const statusOptions: AssertionStatus[] = ['CLAIMED', 'PENDING', 'REVOKED']
const resendingId = ref<string | null>(null)
const resendingFailed = ref(false)

let searchTimer: ReturnType<typeof setTimeout> | null = null

const applyStatus = (event: Event) => {
    const value = (event.target as HTMLSelectElement).value || null
    setParam({ status: value, page: 1 })
}
const applySearch = (event: Event) => {
    const value = (event.target as HTMLInputElement).value || null
    if (searchTimer) clearTimeout(searchTimer)
    searchTimer = setTimeout(() => setParam({ search: value, page: 1 }), 300)
}
const applyFrom = (event: Event) => {
    const value = (event.target as HTMLInputElement).value || null
    setParam({ from: value, page: 1 })
}
const applyTo = (event: Event) => {
    const value = (event.target as HTMLInputElement).value || null
    setParam({ to: value, page: 1 })
}
const resetFilters = () => setParam({ status: null, search: null, from: null, to: null, page: 1 })

onBeforeUnmount(() => {
    if (searchTimer) clearTimeout(searchTimer)
})

const statusBadge = (s: AssertionStatus) => ({
    CLAIMED: 'badge-success',
    PENDING: 'badge-gold',
    REVOKED: 'badge-danger',
}[s] || 'badge-neutral')

const statusLabel = (s: AssertionStatus) => ({
    CLAIMED: 'Reclamada',
    PENDING: 'Pendiente',
    REVOKED: 'Revocada',
}[s] || s)

const emailBadge = (s?: string | null) => ({
    DELIVERED: 'badge-success',
    SENT: 'badge-teal',
    QUEUED: 'badge-neutral',
    BOUNCED: 'badge-danger',
    FAILED: 'badge-danger',
    COMPLAINED: 'badge-danger',
}[s || ''] || 'badge-neutral')

const emailLabel = (s?: string | null) => ({
    DELIVERED: 'Entregado',
    SENT: 'Enviado',
    QUEUED: 'En cola',
    BOUNCED: 'Rebotado',
    FAILED: 'Fallido',
    COMPLAINED: 'Spam',
}[s || ''] || 'Sin registro')

const resendSingle = async (assertionId: string) => {
    resendingId.value = assertionId
    try {
        const res = await fetch(
            `/api/v2/issuers/${props.issuerUuid}/badges/${props.badgeClassUuid}/assertions/${assertionId}/resend-email`,
            {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({}),
            },
        )
        const data = await res.json().catch(() => ({}))
        if (!res.ok)
            throw data
        toast.success({ title: 'Correo reenviado correctamente' })
        await refresh()
    } catch (err: any) {
        toast.error({ title: err?.message || 'No se pudo reenviar el correo' })
    } finally {
        resendingId.value = null
    }
}

const resendFailed = async () => {
    resendingFailed.value = true
    try {
        const res = await fetch(
            `/api/v2/issuers/${props.issuerUuid}/badges/${props.badgeClassUuid}/assertions/resend-failed`,
            { method: 'POST' },
        )
        const data = await res.json().catch(() => ({}))
        if (!res.ok)
            throw data
        if (data.resentCount > 0) {
            toast.success({ title: `Se reenviaron ${data.resentCount} correos fallidos` })
        } else {
            toast.info({ title: 'No hay correos fallidos elegibles para reenvío en este momento' })
        }
        await refresh()
    } catch (err: any) {
        toast.error({ title: err?.message || 'Error al reenviar correos fallidos' })
    } finally {
        resendingFailed.value = false
    }
}

const prevPage = () => setParam('page', params.value.page - 1)
const nextPage = () => setParam('page', params.value.page + 1)
watch(params, () => refresh())
</script>

<template>
    <div class="card overflow-hidden">
        <div class="card-pad pb-4 space-y-4">
            <div class="flex flex-wrap items-end justify-between gap-4">
                <div>
                    <h2 class="font-display text-lg font-semibold">Destinatarios</h2>
                    <p class="text-sm text-ink-soft">Seguimiento de reclamación, estado de correo y revocación.</p>
                </div>
                <div class="flex flex-wrap items-center gap-2">
                    <button type="button" class="btn btn-outline btn-sm" :disabled="resendingFailed" @click="resendFailed">
                        <span v-if="resendingFailed" class="spinner"></span>
                        <template v-else>
                            <Icon name="material-symbols:forward-to-inbox" class="text-lg" />
                            Reenviar a fallidos
                        </template>
                    </button>
                    <button type="button" class="btn btn-ghost btn-sm" @click="resetFilters">
                        <Icon name="material-symbols:filter-alt-off" class="text-lg" />
                        Limpiar filtros
                    </button>
                </div>
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
                <div class="field">
                    <label class="field-label" for="f-status">Estado</label>
                    <select id="f-status" class="select" :value="params.status || ''" @change="applyStatus">
                        <option value="">Todos</option>
                        <option v-for="s in statusOptions" :key="s" :value="s">{{ statusLabel(s) }}</option>
                    </select>
                </div>
                <div class="field">
                    <label class="field-label" for="f-search">Búsqueda</label>
                    <input id="f-search" type="text" class="input" placeholder="Nombre o correo" :value="params.search || ''" @input="applySearch" />
                </div>
                <div class="field">
                    <label class="field-label" for="f-from">Desde</label>
                    <input id="f-from" type="date" class="input" :value="params.from || ''" @change="applyFrom" />
                </div>
                <div class="field">
                    <label class="field-label" for="f-to">Hasta</label>
                    <input id="f-to" type="date" class="input" :value="params.to || ''" @change="applyTo" />
                </div>
            </div>
        </div>

        <div v-if="status === 'pending'" class="px-6 pb-6">
            <div class="space-y-3">
                <div v-for="i in 4" :key="i" class="skeleton h-12 rounded-lg"></div>
            </div>
        </div>

        <div v-else-if="status === 'error'" class="empty">
            <p class="text-sm text-danger">Error al cargar los destinatarios. Intenta de nuevo.</p>
            <button class="btn btn-outline btn-sm" @click="refresh">Reintentar</button>
        </div>

        <div v-else-if="!paginated?.data?.length" class="empty">
            <Icon name="material-symbols:group" class="text-3xl text-ink-soft" />
            <p class="text-sm text-ink-soft">No hay destinatarios que coincidan con los filtros.</p>
        </div>

        <template v-else>
            <div class="overflow-x-auto">
                <table class="table">
                    <thead>
                        <tr>
                            <th>Destinatario</th>
                            <th>Estado</th>
                            <th>Correo</th>
                            <th class="hidden md:table-cell">Emisión</th>
                            <th class="text-right">Acciones</th>
                        </tr>
                    </thead>
                    <tbody>
                        <tr v-for="item in paginated.data" :key="item.assertionId">
                            <td>
                                <div class="flex flex-col min-w-0">
                                    <span class="font-medium">{{ item.recipient?.fullName || 'Sin reclamar' }}</span>
                                    <span v-if="item.recipient?.email" class="text-xs text-ink-soft">{{ item.recipient.email }}</span>
                                    <span v-else-if="item.recipientHint" class="text-xs font-mono text-ink-soft">{{ item.recipientHint }}</span>
                                    <span v-else class="text-xs text-ink-soft">Pendiente de reclamo</span>
                                </div>
                            </td>
                            <td>
                                <span class="badge" :class="statusBadge(item.status)">
                                    <Icon v-if="item.status === 'CLAIMED'" name="material-symbols:verified" class="text-sm" />
                                    <Icon v-else-if="item.status === 'REVOKED'" name="material-symbols:block" class="text-sm" />
                                    {{ statusLabel(item.status) }}
                                </span>
                            </td>
                            <td>
                                <div class="flex flex-col items-start gap-0.5">
                                    <span class="badge" :class="emailBadge(item.emailStatus)" :title="item.emailLastError || ''">
                                        {{ emailLabel(item.emailStatus) }}
                                    </span>
                                    <span v-if="item.emailAttempts" class="text-[11px] text-ink-soft tabular">
                                        {{ item.emailAttempts }} {{ item.emailAttempts === 1 ? 'intento' : 'intentos' }}
                                    </span>
                                </div>
                            </td>
                            <td class="hidden md:table-cell text-ink-soft tabular">{{ item.issuedOn?.slice(0, 10) }}</td>
                            <td class="text-right">
                                <div class="flex justify-end gap-1.5">
                                    <button
                                        v-if="item.status !== 'REVOKED'"
                                        type="button"
                                        class="btn btn-outline btn-sm"
                                        :disabled="resendingId === item.assertionId"
                                        title="Reenviar notificación por correo"
                                        @click="resendSingle(item.assertionId)"
                                    >
                                        <span v-if="resendingId === item.assertionId" class="spinner"></span>
                                        <Icon v-else name="material-symbols:mail" class="text-lg" />
                                    </button>
                                    <a :href="`/api/v2/assertions/${item.assertionId}`" target="_blank" rel="noopener" class="btn btn-outline btn-sm" aria-label="Ver assertion pública">
                                        <Icon name="material-symbols:open-in-new" class="text-lg" />
                                    </a>
                                    <BadgesRevokeAssertionDialog :issuer-uuid="issuerUuid" :badge-class-uuid="badgeClassUuid" :assertion-uuid="item.assertionId"
                                        :is-revoked="item.status === 'REVOKED'" @updated="() => { refresh(); emit('updated') }" />
                                </div>
                            </td>
                        </tr>
                    </tbody>
                </table>
            </div>
            <div class="border-t border-line p-4">
                <AppPagination :meta="paginated?.meta" @prev="prevPage" @next="nextPage" />
            </div>
        </template>
    </div>
</template>
