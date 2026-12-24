<script setup lang="ts">
import { marked } from 'marked'
import DOMPurify from 'dompurify'

const route = useRoute()
const toast = useToast()
const { me } = useAuth()

const code = route.params.code as string
const rotatingToken = computed(() => (typeof route.query.t === 'string' ? route.query.t : undefined))

const preview = ref<any>(null)
const loading = ref(true)
const notFound = ref(false)
const redeeming = ref(false)
const redeemed = ref<any>(null)

const sanitizedCriteria = computed(() => {
    if (!preview.value?.criteriaMd) return ''
    return DOMPurify.sanitize(marked.parse(preview.value.criteriaMd) as string)
})

const loadPreview = async () => {
    loading.value = true
    try {
        const res = await fetch(`/api/v2/claims/${encodeURIComponent(code)}`)
        if (res.status === 404) {
            notFound.value = true
            return
        }
        if (res.ok)
            preview.value = await res.json()
    } finally {
        loading.value = false
    }
}

const loginAndReturn = () => {
    const returnPath = route.fullPath
    try {
        sessionStorage.setItem('obp-return-to', returnPath)
    } catch {
        // ignore storage restrictions
    }
    return navigateTo(`/login?r=${encodeURIComponent(returnPath)}`)
}

const redeem = async () => {
    redeeming.value = true
    try {
        const res = await fetch(`/api/me/claims/${encodeURIComponent(code)}/redeem`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ rotatingToken: rotatingToken.value || null }),
        })
        const data = await res.json().catch(() => ({}))
        if (!res.ok)
            throw data
        redeemed.value = data
        if (data.alreadyClaimed) {
            toast.info({ title: 'Ya tenías esta insignia en tu cuenta' })
        } else {
            toast.success({ title: 'Insignia reclamada correctamente' })
        }
    } catch (err: any) {
        toast.error({ title: err?.message || 'No se pudo reclamar la insignia' })
    } finally {
        redeeming.value = false
    }
}

const statusNotice = computed(() => {
    switch (preview.value?.status) {
        case 'PAUSED': return 'Esta campaña de reclamo se encuentra pausada temporalmente.'
        case 'SCHEDULED': return 'Esta campaña aún no ha comenzado.'
        case 'EXPIRED': return 'El periodo de reclamo para este evento ya finalizó.'
        case 'EXHAUSTED': return 'Se alcanzó el cupo máximo de insignias para esta campaña.'
        default: return null
    }
})

onMounted(() => {
    try {
        if (sessionStorage.getItem('obp-return-to') === route.fullPath)
            sessionStorage.removeItem('obp-return-to')
    } catch {
        // ignore
    }
    loadPreview()
})
</script>

<template>
    <div class="mx-auto max-w-2xl">
        <div v-if="loading" class="card card-pad flex flex-col items-center gap-4">
            <div class="skeleton h-36 w-36 rounded-2xl"></div>
            <div class="skeleton h-7 w-2/3"></div>
            <div class="skeleton h-4 w-1/2"></div>
        </div>

        <div v-else-if="notFound" class="card">
            <div class="empty">
                <Icon name="material-symbols:qr-code-2" class="text-4xl text-ink-soft" />
                <h1 class="font-display text-xl font-semibold">Campaña no encontrada</h1>
                <p class="text-sm text-ink-soft">El enlace o código QR no existe o fue eliminado.</p>
                <NuxtLink to="/" class="btn btn-primary mt-2">Ir al inicio</NuxtLink>
            </div>
        </div>

        <div v-else-if="preview" class="card card-pad flex flex-col items-center text-center gap-6">
            <div class="flex items-center gap-2 text-sm text-ink-soft">
                <img v-if="preview.issuerLogoUrl" :src="preview.issuerLogoUrl" :alt="preview.issuerName" class="h-6 w-6 rounded object-contain" />
                <span class="font-medium text-ink">{{ preview.issuerName }}</span>
                <span>—</span>
                <span>{{ preview.title }}</span>
            </div>

            <div v-if="preview.badgeImageUrl" class="rounded-2xl border border-line-strong bg-surface-2 p-3">
                <img :src="preview.badgeImageUrl" :alt="preview.badgeName" class="h-40 w-40 object-contain rounded-xl" />
            </div>

            <div class="space-y-2">
                <h1 class="font-display text-2xl md:text-3xl font-semibold tracking-tight">{{ preview.badgeName }}</h1>
                <p class="text-sm md:text-base text-ink-soft max-w-lg">{{ preview.badgeDescription }}</p>
            </div>

            <!-- Success state -->
            <div v-if="redeemed" class="w-full rounded-2xl border border-success/30 bg-success/10 p-5 flex flex-col items-center gap-3">
                <Icon name="material-symbols:verified" class="text-4xl text-success" />
                <p class="font-display text-lg font-semibold text-ink">
                    {{ redeemed.alreadyClaimed ? 'Ya tienes esta insignia' : 'Insignia agregada a tu cuenta' }}
                </p>
                <p class="text-sm text-ink-soft">
                    Ahora puedes mostrarla en tu perfil público, compartirla en LinkedIn o descargar su imagen.
                </p>
                <div class="flex flex-wrap justify-center gap-3 pt-2">
                    <NuxtLink to="/profile" class="btn btn-primary">Ver en mi perfil</NuxtLink>
                </div>
            </div>

            <!-- Unavailable state -->
            <div v-else-if="statusNotice" class="w-full rounded-xl border border-line bg-surface-2 p-4 text-sm text-ink-soft">
                {{ statusNotice }}
            </div>

            <!-- Claim action -->
            <div v-else class="w-full flex flex-col items-center gap-3">
                <button v-if="!me" type="button" class="btn btn-primary btn-lg w-full max-w-sm" @click="loginAndReturn">
                    Iniciar sesión con Google y reclamar
                </button>
                <button v-else type="button" class="btn btn-primary btn-lg w-full max-w-sm" :disabled="redeeming" @click="redeem">
                    <span v-if="redeeming" class="spinner"></span>
                    <template v-else>
                        <Icon name="material-symbols:workspace-premium" class="text-xl" />
                        Reclamar insignia
                    </template>
                </button>
                <p v-if="preview.maxClaims" class="text-xs text-ink-soft tabular">
                    {{ preview.currentClaims }} de {{ preview.maxClaims }} insignias reclamadas
                </p>
            </div>

            <!-- Criteria -->
            <div v-if="sanitizedCriteria" class="w-full border-t border-line pt-6 text-left">
                <h2 class="font-display text-sm font-semibold text-ink mb-2">Criterios de obtención</h2>
                <div class="prose prose-sm max-w-none dark:prose-invert" v-html="sanitizedCriteria"></div>
            </div>
        </div>
    </div>
</template>
