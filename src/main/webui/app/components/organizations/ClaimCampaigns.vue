<script setup lang="ts">
import QRCode from 'qrcode'

const props = defineProps<{
    issuerUuid: string
    badgeClassUuid: string
}>()

const toast = useToast()
const campaigns = ref<any[]>([])
const loading = ref(true)
const createOpen = ref(false)
const submitting = ref(false)
const togglingId = ref<string | null>(null)

const toLocalDatetimeInput = (date: Date) => {
    const pad = (n: number) => String(n).padStart(2, '0')
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`
}

const form = reactive({
    title: '',
    startsAt: '',
    expiresAt: '',
    maxClaims: '',
    rotatingTokenEnabled: true,
})

const loadCampaigns = async () => {
    loading.value = true
    try {
        const res = await fetch(`/api/v2/issuers/${props.issuerUuid}/badges/${props.badgeClassUuid}/campaigns`)
        if (res.ok)
            campaigns.value = await res.json()
    } finally {
        loading.value = false
    }
}

const openCreate = () => {
    const now = new Date()
    const inFourHours = new Date(now.getTime() + 4 * 60 * 60 * 1000)
    form.title = ''
    form.startsAt = toLocalDatetimeInput(now)
    form.expiresAt = toLocalDatetimeInput(inFourHours)
    form.maxClaims = ''
    form.rotatingTokenEnabled = true
    createOpen.value = true
}

const createCampaign = async () => {
    submitting.value = true
    try {
        const res = await fetch(`/api/v2/issuers/${props.issuerUuid}/badges/${props.badgeClassUuid}/campaigns`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                title: form.title,
                startsAt: new Date(form.startsAt).toISOString(),
                expiresAt: new Date(form.expiresAt).toISOString(),
                maxClaims: form.maxClaims ? Number(form.maxClaims) : null,
                rotatingTokenEnabled: form.rotatingTokenEnabled,
            }),
        })
        const data = await res.json().catch(() => ({}))
        if (!res.ok)
            throw data
        toast.success({ title: 'Campaña QR creada' })
        createOpen.value = false
        await loadCampaigns()
    } catch (err: any) {
        toast.error({ title: err?.message || 'Error al crear la campaña QR' })
    } finally {
        submitting.value = false
    }
}

const toggleCampaign = async (c: any) => {
    togglingId.value = c.id
    try {
        const res = await fetch(`/api/v2/issuers/${props.issuerUuid}/campaigns/${c.id}/status`, {
            method: 'PATCH',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ isActive: !c.isActive }),
        })
        if (!res.ok) throw await res.json().catch(() => ({}))
        toast.success({ title: c.isActive ? 'Campaña pausada' : 'Campaña reactivada' })
        await loadCampaigns()
    } catch (err: any) {
        toast.error({ title: err?.message || 'No se pudo actualizar la campaña' })
    } finally {
        togglingId.value = null
    }
}

const claimUrl = (code: string) => `${window.location.origin}/claim/${code}`

const downloadQr = async (c: any) => {
    try {
        const dataUrl = await QRCode.toDataURL(claimUrl(c.code), { width: 800, margin: 2 })
        const a = document.createElement('a')
        a.href = dataUrl
        a.download = `qr-${c.code}.png`
        a.click()
    } catch {
        toast.error({ title: 'No se pudo generar la imagen QR' })
    }
}

const statusMeta = (status: string) => ({
    ACTIVE: { label: 'Activa', cls: 'badge-success' },
    SCHEDULED: { label: 'Programada', cls: 'badge-teal' },
    PAUSED: { label: 'Pausada', cls: 'badge-gold' },
    EXPIRED: { label: 'Expirada', cls: 'badge-neutral' },
    EXHAUSTED: { label: 'Agotada', cls: 'badge-danger' },
}[status] || { label: status, cls: 'badge-neutral' })

onMounted(loadCampaigns)
</script>

<template>
    <div class="card overflow-hidden">
        <div class="card-pad pb-4 flex flex-wrap items-end justify-between gap-4">
            <div>
                <h2 class="font-display text-lg font-semibold">Campañas de reclamo por QR</h2>
                <p class="text-sm text-ink-soft">Habilita reclamo masivo en eventos presenciales o transmisiones en vivo.</p>
            </div>
            <button type="button" class="btn btn-primary btn-sm" @click="openCreate">
                <Icon name="material-symbols:qr-code-2" class="text-lg" />
                Nueva campaña QR
            </button>
        </div>

        <div v-if="loading" class="px-6 pb-6 space-y-3">
            <div v-for="i in 2" :key="i" class="skeleton h-14 rounded-lg"></div>
        </div>

        <div v-else-if="!campaigns.length" class="empty">
            <Icon name="material-symbols:qr-code-2" class="text-3xl text-ink-soft" />
            <p class="text-sm text-ink-soft">Aún no hay campañas QR creadas para esta insignia.</p>
        </div>

        <div v-else class="overflow-x-auto">
            <table class="table">
                <thead>
                    <tr>
                        <th>Campaña</th>
                        <th>Estado</th>
                        <th>Canjes</th>
                        <th>Seguridad</th>
                        <th class="text-right">Acciones</th>
                    </tr>
                </thead>
                <tbody>
                    <tr v-for="c in campaigns" :key="c.id">
                        <td>
                            <div class="flex flex-col">
                                <span class="font-medium">{{ c.title }}</span>
                                <span class="text-xs font-mono text-ink-soft">/claim/{{ c.code }}</span>
                            </div>
                        </td>
                        <td>
                            <span class="badge" :class="statusMeta(c.status).cls">{{ statusMeta(c.status).label }}</span>
                        </td>
                        <td class="tabular font-medium">
                            {{ c.currentClaims }}<span v-if="c.maxClaims" class="text-ink-soft"> / {{ c.maxClaims }}</span>
                        </td>
                        <td>
                            <span v-if="c.rotatingTokenEnabled" class="badge badge-teal">QR dinámico</span>
                            <span v-else class="badge badge-neutral">QR estático</span>
                        </td>
                        <td class="text-right">
                            <div class="flex justify-end gap-1.5">
                                <NuxtLink :to="`/organizations/${issuerUuid}/campaigns/${c.id}/present`" target="_blank"
                                    class="btn btn-primary btn-sm" title="Proyectar en Modo Evento">
                                    <Icon name="material-symbols:present-to-all" class="text-lg" />
                                    Proyectar
                                </NuxtLink>
                                <button v-if="!c.rotatingTokenEnabled" type="button" class="btn btn-outline btn-sm"
                                    title="Copiar enlace" @click="copy(claimUrl(c.code), 'Enlace de reclamo copiado')">
                                    <Icon name="material-symbols:link" class="text-lg" />
                                </button>
                                <button v-if="!c.rotatingTokenEnabled" type="button" class="btn btn-outline btn-sm"
                                    title="Descargar QR PNG" @click="downloadQr(c)">
                                    <Icon name="material-symbols:download" class="text-lg" />
                                </button>
                                <button type="button" class="btn btn-outline btn-sm" :disabled="togglingId === c.id"
                                    :title="c.isActive ? 'Pausar campaña' : 'Reactivar campaña'" @click="toggleCampaign(c)">
                                    <Icon :name="c.isActive ? 'material-symbols:pause' : 'material-symbols:play-arrow'" class="text-lg" />
                                </button>
                            </div>
                        </td>
                    </tr>
                </tbody>
            </table>
        </div>
    </div>

    <AppModal v-model="createOpen" title="Nueva campaña de reclamo por QR" size="lg"
        subtitle="Configura las fechas, el límite de personas y la seguridad del código QR para tu evento.">
        <form @submit.prevent="createCampaign" class="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div class="field md:col-span-2">
                <label class="field-label" for="qr-title">Título del evento / campaña *</label>
                <input id="qr-title" v-model="form.title" type="text" class="input" placeholder="Ej. Conferencia anual — Taller de introducción" required />
            </div>
            <div class="field">
                <label class="field-label" for="qr-start">Inicio *</label>
                <input id="qr-start" v-model="form.startsAt" type="datetime-local" class="input" required />
            </div>
            <div class="field">
                <label class="field-label" for="qr-end">Expiración *</label>
                <input id="qr-end" v-model="form.expiresAt" type="datetime-local" class="input" required />
            </div>
            <div class="field md:col-span-2">
                <label class="field-label" for="qr-max">Cupo máximo (opcional)</label>
                <input id="qr-max" v-model="form.maxClaims" type="number" min="1" class="input" placeholder="Dejar vacío para cupo ilimitado" />
            </div>
            <label class="md:col-span-2 flex items-start gap-3 rounded-xl border border-line bg-surface-2 p-4 cursor-pointer">
                <input type="checkbox" v-model="form.rotatingTokenEnabled" class="mt-0.5 h-4 w-4 accent-[var(--teal)]" />
                <span class="text-sm text-ink-soft">
                    <strong class="block text-ink">QR dinámico (recomendado para eventos en vivo)</strong>
                    El código cambia cada 30 segundos en el Modo Evento para evitar que una foto compartida fuera del recinto siga permitiendo reclamos.
                </span>
            </label>
            <div class="md:col-span-2 flex justify-end gap-3 pt-2">
                <button type="button" class="btn btn-ghost" @click="createOpen = false">Cancelar</button>
                <button class="btn btn-primary" :disabled="submitting">
                    <span v-if="submitting" class="spinner"></span>
                    <template v-else>Crear campaña QR</template>
                </button>
            </div>
        </form>
    </AppModal>
</template>
