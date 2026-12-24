<script setup lang="ts">
import QRCode from 'qrcode'

definePageMeta({ layout: false })

const route = useRoute()
const toast = useToast()
const issuerId = route.params.id as string
const campaignId = route.params.campaignId as string

const live = ref<any>(null)
const qrSvg = ref('')
const error = ref<string | null>(null)
const secondsLeft = ref(30)
const isFullscreen = ref(false)

let pollTimer: ReturnType<typeof setInterval> | null = null
let tickTimer: ReturnType<typeof setInterval> | null = null

const currentClaimUrl = computed(() => {
    if (!live.value) return ''
    const base = `${window.location.origin}/claim/${live.value.code}`
    return live.value.rotatingTokenEnabled && live.value.rotatingToken
        ? `${base}?t=${encodeURIComponent(live.value.rotatingToken)}`
        : base
})

const renderQr = async () => {
    if (!currentClaimUrl.value) return
    qrSvg.value = await QRCode.toString(currentClaimUrl.value, {
        type: 'svg',
        margin: 2,
        width: 360,
        color: { dark: '#0B1B33', light: '#FFFFFF' },
    })
}

const fetchLive = async () => {
    try {
        const res = await fetch(`/api/v2/issuers/${issuerId}/campaigns/${campaignId}/live`)
        const data = await res.json().catch(() => ({}))
        if (!res.ok) throw data
        const prevToken = live.value?.rotatingToken
        live.value = data
        if (data.rotatingTokenEnabled)
            secondsLeft.value = data.tokenExpiresInSeconds || 30
        if (!qrSvg.value || prevToken !== data.rotatingToken)
            await renderQr()
        error.value = null
    } catch (err: any) {
        error.value = err?.message || 'No se pudo cargar la campaña en vivo'
    }
}

const togglePause = async () => {
    if (!live.value) return
    try {
        const res = await fetch(`/api/v2/issuers/${issuerId}/campaigns/${campaignId}/status`, {
            method: 'PATCH',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ isActive: !live.value.isActive }),
        })
        if (res.ok) {
            await fetchLive()
            toast.success({ title: live.value.isActive ? 'Campaña activa' : 'Campaña pausada' })
        }
    } catch {
        toast.error({ title: 'No se pudo cambiar el estado' })
    }
}

const toggleFullscreen = async () => {
    try {
        if (!document.fullscreenElement) {
            await document.documentElement.requestFullscreen()
            isFullscreen.value = true
        } else {
            await document.exitFullscreen()
            isFullscreen.value = false
        }
    } catch {
        // ignore if unsupported
    }
}

onMounted(async () => {
    await fetchLive()
    pollTimer = setInterval(fetchLive, 4000)
    tickTimer = setInterval(() => {
        if (live.value?.rotatingTokenEnabled && secondsLeft.value > 0)
            secondsLeft.value -= 1
    }, 1000)
})

onBeforeUnmount(() => {
    if (pollTimer) clearInterval(pollTimer)
    if (tickTimer) clearInterval(tickTimer)
})
</script>

<template>
    <div class="min-h-[100dvh] bg-[#071223] text-[#E6EEF7] flex flex-col justify-between p-6 md:p-10">
        <!-- Top bar -->
        <header class="flex flex-wrap items-center justify-between gap-4">
            <div class="flex items-center gap-3">
                <AppLogo :size="36" />
                <div v-if="live">
                    <p class="text-xs text-[#94A8BF]">{{ live.issuerName }}</p>
                    <p class="font-display text-base font-semibold">{{ live.title }}</p>
                </div>
            </div>
            <div class="flex items-center gap-2">
                <button v-if="live" type="button" class="btn btn-outline btn-sm !text-white !border-white/20" @click="togglePause">
                    <Icon :name="live.isActive ? 'material-symbols:pause' : 'material-symbols:play-arrow'" class="text-lg" />
                    {{ live.isActive ? 'Pausar' : 'Reanudar' }}
                </button>
                <button type="button" class="btn btn-outline btn-sm !text-white !border-white/20" @click="toggleFullscreen">
                    <Icon :name="isFullscreen ? 'material-symbols:fullscreen-exit' : 'material-symbols:fullscreen'" class="text-lg" />
                    {{ isFullscreen ? 'Salir' : 'Pantalla completa' }}
                </button>
            </div>
        </header>

        <!-- Main presentation stage -->
        <main class="my-auto py-8">
            <div v-if="error" class="mx-auto max-w-md text-center space-y-4">
                <p class="text-danger font-medium">{{ error }}</p>
                <NuxtLink :to="`/organizations/${issuerId}`" class="btn btn-primary">Volver a la organización</NuxtLink>
            </div>

            <div v-else-if="live" class="mx-auto max-w-5xl grid grid-cols-1 lg:grid-cols-12 gap-10 items-center">
                <!-- Left: Badge details & live counter -->
                <div class="lg:col-span-6 flex flex-col items-center lg:items-start text-center lg:text-left gap-6">
                    <div v-if="live.badgeImageUrl" class="rounded-2xl border border-white/15 bg-white/5 p-3">
                        <img :src="live.badgeImageUrl" :alt="live.badgeName" class="h-28 w-28 object-contain rounded-xl" />
                    </div>
                    <div>
                        <span class="badge badge-gold mb-3">Escanea para reclamar tu insignia</span>
                        <h1 class="font-display text-4xl md:text-5xl font-semibold tracking-tight text-white">
                            {{ live.badgeName }}
                        </h1>
                        <p class="mt-3 text-lg text-[#94A8BF]">
                            Abre la cámara de tu teléfono, escanea el código QR e inicia sesión con Google para reclamarla al instante.
                        </p>
                    </div>

                    <div class="flex flex-wrap items-center gap-6 pt-2">
                        <div class="rounded-2xl border border-white/15 bg-white/5 px-6 py-4">
                            <p class="text-xs text-[#94A8BF]">Insignias reclamadas</p>
                            <p class="font-display text-4xl font-semibold tabular text-[#22D3EE]">
                                {{ live.currentClaims }}<span v-if="live.maxClaims" class="text-xl text-[#94A8BF]"> / {{ live.maxClaims }}</span>
                            </p>
                        </div>
                        <div class="rounded-2xl border border-white/15 bg-white/5 px-6 py-4">
                            <p class="text-xs text-[#94A8BF]">Estado</p>
                            <p class="font-display text-xl font-semibold mt-1" :class="live.status === 'ACTIVE' ? 'text-[#2FBF86]' : 'text-[#E8B545]'">
                                {{ live.status === 'ACTIVE' ? 'Activa' : live.status === 'PAUSED' ? 'Pausada' : live.status }}
                            </p>
                        </div>
                    </div>
                </div>

                <!-- Right: High-contrast QR box -->
                <div class="lg:col-span-6 flex flex-col items-center gap-4">
                    <div class="rounded-3xl bg-white p-6 shadow-2xl border-4 border-[#E8B545]/60">
                        <div v-if="live.status !== 'ACTIVE'" class="flex h-[320px] w-[320px] flex-col items-center justify-center text-center text-[#0B1B33] p-6">
                            <Icon name="material-symbols:pause-circle" class="text-5xl text-[#0E7490] mb-3" />
                            <p class="font-display text-xl font-semibold">Campaña no disponible</p>
                            <p class="text-sm text-[#40536B] mt-1">Estado actual: {{ live.status }}</p>
                        </div>
                        <div v-else class="w-[300px] sm:w-[340px] aspect-square [&>svg]:w-full [&>svg]:h-full" v-html="qrSvg"></div>
                    </div>

                    <div v-if="live.rotatingTokenEnabled && live.status === 'ACTIVE'" class="w-full max-w-[360px] space-y-1.5">
                        <div class="flex justify-between text-xs text-[#94A8BF]">
                            <span>Código dinámico activo</span>
                            <span class="font-mono tabular">Renueva en {{ secondsLeft }}s</span>
                        </div>
                        <div class="h-1.5 w-full rounded-full bg-white/10 overflow-hidden">
                            <div class="h-full w-full rounded-full bg-[#22D3EE] origin-left transition-transform duration-1000"
                                :style="{ transform: `scaleX(${Math.max(0, secondsLeft / 30)})` }"></div>
                        </div>
                    </div>

                    <p v-if="!live.rotatingTokenEnabled" class="font-mono text-sm text-[#94A8BF]">
                        {{ currentClaimUrl }}
                    </p>
                </div>
            </div>
        </main>

        <footer class="text-center text-xs text-[#94A8BF]">
            Open Badges Platform · Estándar Open Badges 2.0 (1EdTech)
        </footer>
    </div>
</template>
