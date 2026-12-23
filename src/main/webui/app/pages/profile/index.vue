<script setup>
const { me } = useAuth()
const route = useRoute()

const profileUrl = computed(() => `${window.location.origin}/u/${me.value?.account?.id}`)

const initials = computed(() => {
    const name = me?.value?.account?.fullName || ''
    return name.split(' ').filter(Boolean).slice(0, 2).map(p => p[0]).join('').toUpperCase()
})

onMounted(() => {
    if (route.query.verify)
        navigateTo({ path: '/settings', query: { verify: route.query.verify } }, { replace: true })
})
</script>

<template>
    <div class="flex flex-col gap-8">
        <!-- Compact identity header -->
        <div class="card card-pad flex flex-col sm:flex-row items-center justify-between gap-5">
            <div class="flex flex-col sm:flex-row items-center gap-4 text-center sm:text-left min-w-0">
                <div class="relative shrink-0">
                    <span class="flex h-16 w-16 items-center justify-center rounded-2xl bg-gradient-to-br from-[#0e7490] to-[#0b1b33] text-xl font-bold text-white shadow-card">
                        {{ initials || '?' }}
                    </span>
                    <span class="absolute -bottom-1 -right-1 flex h-5 w-5 items-center justify-center rounded-full bg-success text-white border-2 border-surface">
                        <Icon name="material-symbols:verified" class="text-xs" />
                    </span>
                </div>
                <div class="min-w-0">
                    <h1 class="font-display text-2xl font-semibold tracking-tight truncate">{{ me?.account?.fullName }}</h1>
                    <p class="text-sm text-ink-soft truncate">{{ me?.account?.email }}</p>
                </div>
            </div>

            <div class="flex flex-wrap items-center justify-center gap-2 shrink-0">
                <button v-if="me?.account?.id" type="button" class="btn btn-outline btn-sm"
                    @click="copy(profileUrl, 'Enlace de perfil público copiado')">
                    <Icon name="material-symbols:link" class="text-base" />
                    Copiar perfil
                </button>
                <NuxtLink v-if="me?.account?.id" :to="`/u/${me.account.id}`" target="_blank" class="btn btn-outline btn-sm">
                    <Icon name="material-symbols:open-in-new" class="text-base" />
                    Ver público
                </NuxtLink>
                <NuxtLink to="/settings" class="btn btn-ghost btn-sm">
                    <Icon name="material-symbols:settings" class="text-base" />
                    Configuración
                </NuxtLink>
            </div>
        </div>

        <!-- Credentials gallery -->
        <ProfileMyCredentials />
    </div>
</template>
