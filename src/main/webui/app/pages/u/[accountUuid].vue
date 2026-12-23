<script setup>
import dayjs from 'dayjs'
import { getApiV2AccountsAccountUuid } from '~/services/public-account-resource/public-account-resource'
import { getApiV2AccountsAccountUuidAssertions } from '~/services/public-account-assertion-resource/public-account-assertion-resource'

const route = useRoute()
const accountUuid = route.params.accountUuid

const { params, setParam } = useParams('publicAccountAssertions-' + accountUuid, { page: 1, size: 12 })

const { data: profilePayload, status: profileStatus } = useLazyAsyncData('publicProfile-' + accountUuid, () => getApiV2AccountsAccountUuid(accountUuid))
const { data: assertionsPayload, status: assertionsStatus, refresh } = useLazyAsyncData('publicAssertions-' + accountUuid, () =>
    getApiV2AccountsAccountUuidAssertions(accountUuid, params.value))

watch(params, _ => refresh())

const profile = computed(() => profilePayload.value?.status == 200 ? profilePayload.value.data : null)
const notFound = computed(() => profilePayload.value?.status == 404)
const loading = computed(() => profileStatus.value !== 'success' && !notFound.value)
const assertions = computed(() => assertionsPayload.value?.status == 200 ? assertionsPayload.value.data : null)

const initials = computed(() => {
    const name = profile.value?.fullName || ''
    return name.split(' ').filter(Boolean).slice(0, 2).map(p => p[0]).join('').toUpperCase()
})

const roleLine = computed(() => {
    const title = profile.value?.jobTitle
    const company = profile.value?.company
    if (title && company) return `${title} en ${company}`
    return title || company || ''
})

const profileUrl = computed(() => `${window.location.origin}/u/${accountUuid}`)

const formatDate = (iso) => dayjs(iso).format('DD MMM YYYY')

const copyProfileUrl = () => copy(profileUrl.value, 'Enlace de perfil copiado')

const prevPage = _ => setParam('page', params.value.page - 1)
const nextPage = _ => setParam('page', params.value.page + 1)

useSeoMeta({
    title: () => (profile.value ? `Insignias de ${profile.value.fullName}` : 'Perfil de insignias'),
    ogTitle: () => (profile.value ? `Insignias de ${profile.value.fullName}` : 'Perfil de insignias'),
    ogDescription: () => (profile.value
        ? `${profile.value.totalPublic} insignias verificables en Open Badges Platform`
        : 'Insignias digitales verificables'),
    ogImage: () => profile.value?.avatarUrl || assertions.value?.data?.[0]?.badgeClassImageUrl || `${window.location.origin}/brand/logo.svg`,
    ogType: 'profile',
})
</script>

<template>
    <div>
        <!-- Not found -->
        <div v-if="notFound" class="card max-w-xl mx-auto">
            <div class="empty">
                <Icon name="material-symbols:person-off" class="text-3xl text-ink-soft" />
                <h3 class="font-display text-lg font-semibold text-ink">Perfil no encontrado</h3>
                <p class="max-w-sm text-sm text-ink-soft">El perfil que buscas no existe o fue eliminado.</p>
                <NuxtLink to="/" class="btn btn-primary btn-sm">Ir al inicio</NuxtLink>
            </div>
        </div>

        <!-- Loading -->
        <div v-else-if="loading" class="grid grid-cols-1 lg:grid-cols-[296px_minmax(0,1fr)] gap-6 lg:gap-8 items-start">
            <div class="card p-5 flex flex-col gap-4">
                <div class="skeleton h-20 w-20 rounded-2xl"></div>
                <div class="skeleton h-6 w-3/4"></div>
                <div class="skeleton h-4 w-1/2"></div>
            </div>
            <div class="grid grid-cols-1 min-[360px]:grid-cols-2 sm:grid-cols-3 xl:grid-cols-4 gap-4">
                <div v-for="i in 8" :key="i" class="card p-3 sm:p-4">
                    <div class="skeleton aspect-[5/4] rounded-lg"></div>
                    <div class="skeleton h-4 w-3/4 mt-4"></div>
                    <div class="skeleton h-3 w-1/2 mt-2"></div>
                </div>
            </div>
        </div>

        <!-- Two-column layout -->
        <div v-else-if="profile" class="grid grid-cols-1 lg:grid-cols-[296px_minmax(0,1fr)] gap-6 lg:gap-8 items-start">
            <!-- Left identity sidebar -->
            <aside class="card p-5 flex flex-col gap-5 lg:sticky lg:top-24">
                <img v-if="profile.avatarUrl" :src="profile.avatarUrl" :alt="profile.fullName"
                    class="h-20 w-20 rounded-2xl object-cover border border-line-strong shrink-0" />
                <span v-else class="flex h-20 w-20 items-center justify-center rounded-2xl bg-[#0b1b33] border border-line-strong text-2xl font-semibold text-white shrink-0">
                    {{ initials || '?' }}
                </span>

                <div class="flex flex-col gap-1 min-w-0">
                    <h1 class="font-display text-2xl font-semibold tracking-tight leading-snug text-ink break-words">
                        {{ profile.fullName }}
                    </h1>
                    <p v-if="roleLine" class="text-sm text-ink break-words">{{ roleLine }}</p>
                    <p class="text-sm text-ink-soft tabular">
                        {{ profile.totalPublic }} {{ profile.totalPublic == 1 ? 'insignia verificable' : 'insignias verificables' }}
                    </p>
                </div>

                <ProfileProfileLinks
                    :website-url="profile.websiteUrl"
                    :github-url="profile.githubUrl"
                    :gitlab-url="profile.gitlabUrl"
                    :linkedin-url="profile.linkedinUrl"
                    :stackoverflow-url="profile.stackoverflowUrl"
                    :x-url="profile.xUrl"
                />

                <div class="border-t border-line pt-4">
                    <button type="button" class="btn btn-outline btn-sm btn-block" @click="copyProfileUrl">
                        <Icon name="material-symbols:link" class="text-[18px]" />
                        Copiar enlace de perfil
                    </button>
                </div>
            </aside>

            <!-- Right badges gallery -->
            <section class="min-w-0 flex flex-col gap-5">
                <div class="flex items-baseline gap-3">
                    <h2 class="font-display text-2xl font-semibold tracking-tight text-ink">Insignias</h2>
                    <span v-if="profile.totalPublic" class="font-mono text-xs text-ink-soft tabular">
                        {{ profile.totalPublic }}
                    </span>
                </div>

                <!-- Loading assertions -->
                <div v-if="assertionsStatus === 'pending'" class="grid grid-cols-1 min-[360px]:grid-cols-2 sm:grid-cols-3 xl:grid-cols-4 gap-4">
                    <div v-for="i in 4" :key="i" class="card p-3 sm:p-4">
                        <div class="skeleton aspect-[5/4] rounded-lg"></div>
                        <div class="skeleton h-4 w-3/4 mt-4"></div>
                        <div class="skeleton h-3 w-1/2 mt-2"></div>
                    </div>
                </div>

                <!-- Empty -->
                <div v-else-if="!assertions?.data?.length" class="card">
                    <div class="empty">
                        <Icon name="material-symbols:workspace-premium" class="text-3xl text-ink-soft" />
                        <h3 class="font-display text-lg font-semibold text-ink">Aún no hay insignias públicas</h3>
                        <p class="max-w-sm text-sm text-ink-soft">Este perfil no ha hecho públicas sus insignias hasta el momento.</p>
                    </div>
                </div>

                <!-- Grid -->
                <template v-else>
                    <div class="grid grid-cols-1 min-[360px]:grid-cols-2 sm:grid-cols-3 xl:grid-cols-4 gap-4">
                        <a v-for="assertion in assertions.data" :key="assertion.id" :href="assertion.url" target="_blank"
                            rel="noopener" class="card card-hover p-3 sm:p-4 flex flex-col min-w-0">
                            <div class="rounded-lg bg-surface-2 p-4 aspect-[5/4] flex items-center justify-center overflow-hidden">
                                <img :src="assertion.badgeClassImageUrl" :alt="assertion.badgeClassName"
                                    class="max-h-full max-w-full object-contain" />
                            </div>
                            <div class="mt-3 flex-1 flex flex-col gap-1 min-w-0">
                                <h3 class="font-display text-sm font-semibold leading-snug text-ink line-clamp-2">
                                    {{ assertion.badgeClassName }}
                                </h3>
                                <p class="text-xs text-ink-soft line-clamp-1">{{ assertion.issuerName }}</p>
                            </div>
                            <span class="mt-3 text-xs text-ink-soft tabular">{{ formatDate(assertion.issuedOn) }}</span>
                        </a>
                    </div>

                    <AppPagination :meta="assertions?.meta" @prev="prevPage" @next="nextPage" />
                </template>
            </section>
        </div>
    </div>
</template>
