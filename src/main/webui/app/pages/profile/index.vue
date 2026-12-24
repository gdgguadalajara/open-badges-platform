<script setup>
const { me } = useAuth()
const route = useRoute()

const profileUrl = computed(() => `${window.location.origin}/u/${me.value?.account?.id}`)

const initials = computed(() => {
    const name = me?.value?.account?.fullName || ''
    return name.split(' ').filter(Boolean).slice(0, 2).map(p => p[0]).join('').toUpperCase()
})

const avatarUrl = computed(() =>
    me.value?.account?.avatarImageId ? `/api/storage/images/${me.value.account.avatarImageId}` : null
)

const roleLine = computed(() => {
    const title = me.value?.account?.jobTitle
    const company = me.value?.account?.company
    if (title && company) return `${title} en ${company}`
    return title || company || ''
})

const linkedCount = computed(() => me.value?.linkedEmails?.length || 0)
const orgCount = computed(() => me.value?.memberships?.length || 0)

onMounted(() => {
    if (route.query.verify) {
        navigateTo({ path: '/settings', query: { verify: route.query.verify } }, { replace: true })
        return
    }
    try {
        const returnTo = sessionStorage.getItem('obp-return-to') || ''
        if (returnTo.startsWith('/') && !returnTo.startsWith('//') && returnTo !== '/profile') {
            sessionStorage.removeItem('obp-return-to')
            navigateTo(returnTo, { replace: true })
        }
    } catch {
        // ignore
    }
})
</script>

<template>
    <div class="grid grid-cols-1 lg:grid-cols-[296px_minmax(0,1fr)] gap-6 lg:gap-8 items-start">
        <!-- Left profile sidebar -->
        <aside class="card p-5 flex flex-col gap-5 lg:sticky lg:top-24">
            <img v-if="avatarUrl" :src="avatarUrl" :alt="me?.account?.fullName || 'Foto de perfil'"
                class="h-20 w-20 rounded-2xl object-cover border border-line-strong shrink-0" />
            <span v-else class="flex h-20 w-20 items-center justify-center rounded-2xl bg-[#0b1b33] border border-line-strong text-2xl font-semibold text-white shrink-0">
                {{ initials || '?' }}
            </span>

            <div class="flex flex-col gap-1 min-w-0">
                <h1 class="font-display text-2xl font-semibold tracking-tight leading-snug text-ink break-words">
                    {{ me?.account?.fullName }}
                </h1>
                <p v-if="roleLine" class="text-sm text-ink break-words">{{ roleLine }}</p>
                <p class="text-sm text-ink-soft break-all">{{ me?.account?.email }}</p>
            </div>

            <ProfileLinks
                :website-url="me?.account?.websiteUrl"
                :github-url="me?.account?.githubUrl"
                :gitlab-url="me?.account?.gitlabUrl"
                :linkedin-url="me?.account?.linkedinUrl"
                :stackoverflow-url="me?.account?.stackoverflowUrl"
                :x-url="me?.account?.xUrl"
            />

            <div v-if="linkedCount > 0 || orgCount > 0" class="border-t border-line pt-4 flex flex-col gap-2.5 text-sm">
                <NuxtLink v-if="linkedCount > 0" to="/settings"
                    class="flex items-center gap-2.5 text-ink-soft hover:text-ink transition-colors">
                    <Icon name="material-symbols:mail-outline" class="text-[18px] shrink-0" />
                    <span class="tabular">{{ linkedCount }} {{ linkedCount === 1 ? 'correo vinculado' : 'correos vinculados' }}</span>
                </NuxtLink>
                <NuxtLink v-if="orgCount > 0" to="/hubs"
                    class="flex items-center gap-2.5 text-ink-soft hover:text-ink transition-colors">
                    <Icon name="material-symbols:domain" class="text-[18px] shrink-0" />
                    <span class="tabular">{{ orgCount }} {{ orgCount === 1 ? 'organización' : 'organizaciones' }}</span>
                </NuxtLink>
            </div>

            <div class="border-t border-line pt-4 flex items-center justify-between gap-2">
                <NuxtLink to="/settings" class="btn btn-outline btn-sm">
                    <Icon name="material-symbols:edit" class="text-[18px]" />
                    Editar perfil
                </NuxtLink>
                <div class="flex items-center gap-1.5">
                    <NuxtLink v-if="me?.account?.id" :to="`/u/${me.account.id}`" target="_blank"
                        class="btn btn-outline btn-icon btn-sm"
                        aria-label="Ver perfil público"
                        title="Ver perfil público">
                        <Icon name="material-symbols:visibility" class="text-[18px]" />
                    </NuxtLink>
                    <button v-if="me?.account?.id" type="button"
                        class="btn btn-outline btn-icon btn-sm"
                        aria-label="Copiar enlace de perfil público"
                        title="Copiar enlace de perfil"
                        @click="copy(profileUrl, 'Enlace de perfil copiado')">
                        <Icon name="material-symbols:share" class="text-[18px]" />
                    </button>
                </div>
            </div>
        </aside>

        <!-- Right badges gallery -->
        <div class="min-w-0">
            <ProfileMyCredentials />
        </div>
    </div>
</template>
