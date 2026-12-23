<script setup>
import dayjs from 'dayjs'
import { getApiAdminMeAssertions } from '~/services/admin-resource/admin-resource'
import { putApiMeAssertionsUuidVisibility } from '~/services/my-assertion-resource/my-assertion-resource'

const toast = useToast()
const { params, setParam } = useParams('myProfileAssertionsParams', { page: 1, sort: 'issuedOn,desc' })
const { data: paginatedAssertions, status, refresh } = useLazyAsyncData(
    'myProfileAssertions',
    () => getApiAdminMeAssertions(params.value),
    { transform: (data) => data.data },
)

const togglingId = ref(null)
const shareDialog = ref(null)
const shareModalOpen = ref(false)

const formatDate = (iso) => dayjs(iso).format('DD MMM YYYY')

const toggleSort = () => {
    const next = params.value.sort === 'issuedOn,desc' ? 'issuedOn,asc' : 'issuedOn,desc'
    setParam('sort', next)
    setParam('page', 1)
}

const toggleVisibility = (assertion) => {
    if (assertion.isRevoked)
        return toast.error({ title: 'No puedes cambiar la visibilidad de una insignia revocada' })
    togglingId.value = assertion.id
    putApiMeAssertionsUuidVisibility(assertion.id, { isPublic: !assertion.isPublic })
        .then(({ status }) => status == 200 ? Promise.resolve() : Promise.reject())
        .then(() => {
            assertion.isPublic = !assertion.isPublic
            toast.success({ title: `"${assertion.badgeClass.name}" ${assertion.isPublic ? 'ahora es pública' : 'ahora es privada'}` })
        })
        .catch(() => toast.error({ title: 'Error al cambiar la visibilidad' }))
        .finally(() => { togglingId.value = null })
}

const openAssertion = (assertion) => {
    const features = { toolbar: false, location: false, menubar: false, width: 800, height: 600, scrollbars: true }
    window.open(
        `/api/v2/assertions/${assertion.id}`,
        assertion.badgeClass.name,
        Object.keys(features).map(key => `${key}=${features[key]}`).join(','),
    )
}

const assertionPublicUrl = (assertion) => `${window.location.origin}/api/v2/assertions/${assertion.id}`

const generateShareOnLinkedinUrl = (assertion) => {
    const date = new Date(assertion.issuedOn)
    const params = new URLSearchParams({
        startTask: 'CERTIFICATION_NAME',
        name: assertion.badgeClass.name,
        organizationName: assertion.badgeClass.issuer.name,
        issueYear: date.getFullYear().toString(),
        issueMonth: (date.getMonth() + 1).toString(),
        certId: assertion.id,
        certUrl: assertionPublicUrl(assertion),
    })
    return `https://www.linkedin.com/profile/add?${params.toString()}`
}

const generateShareOnTwitterUrl = (assertion) => {
    const text = encodeURIComponent(`Acabo de recibir la insignia "${assertion.badgeClass.name}" de ${assertion.badgeClass.issuer.name}`)
    const url = encodeURIComponent(assertionPublicUrl(assertion))
    return `https://twitter.com/intent/tweet?text=${text}&url=${url}&hashtags=OpenBadges`
}

const openShare = (assertion) => {
    shareDialog.value = assertion
    shareModalOpen.value = true
}

const prevPage = () => setParam('page', params.value.page - 1)
const nextPage = () => setParam('page', params.value.page + 1)
watch(params, () => refresh())

defineExpose({ refresh })
</script>

<template>
    <section class="flex flex-col gap-5">
        <div class="flex flex-wrap items-center justify-between gap-4">
            <div class="flex items-baseline gap-3">
                <h2 class="font-display text-2xl font-semibold tracking-tight text-ink">Mis insignias</h2>
                <span v-if="paginatedAssertions?.meta?.totalRecords" class="font-mono text-xs text-ink-soft tabular">
                    {{ paginatedAssertions.meta.totalRecords }}
                </span>
            </div>
            <button type="button" class="btn btn-outline btn-sm" @click="toggleSort">
                <Icon name="material-symbols:sort" class="text-[18px]" />
                {{ params.sort === 'issuedOn,asc' ? 'Más antiguas' : 'Más recientes' }}
            </button>
        </div>

        <!-- Loading -->
        <div v-if="status === 'pending'" class="grid grid-cols-1 min-[360px]:grid-cols-2 sm:grid-cols-3 xl:grid-cols-4 gap-4">
            <div v-for="i in 8" :key="i" class="card p-3 sm:p-4">
                <div class="skeleton aspect-[5/4] rounded-lg"></div>
                <div class="skeleton h-4 w-3/4 mt-4"></div>
                <div class="skeleton h-3 w-1/2 mt-2"></div>
            </div>
        </div>

        <!-- Error -->
        <div v-else-if="status === 'error'" class="card">
            <div class="empty">
                <p class="text-sm text-danger">No se pudieron cargar tus insignias</p>
                <button type="button" class="btn btn-outline btn-sm" @click="refresh">Reintentar</button>
            </div>
        </div>

        <!-- Empty -->
        <div v-else-if="!paginatedAssertions?.data?.length" class="card">
            <div class="empty">
                <Icon name="material-symbols:workspace-premium" class="text-3xl text-ink-soft" />
                <h3 class="font-display text-lg font-semibold text-ink">Aún no tienes insignias</h3>
                <p class="max-w-sm text-sm text-ink-soft">Cuando una organización te envíe una insignia o reclames una con código QR, aparecerá aquí.</p>
            </div>
        </div>

        <!-- Grid -->
        <template v-else>
            <div class="grid grid-cols-1 min-[360px]:grid-cols-2 sm:grid-cols-3 xl:grid-cols-4 gap-4">
                <article v-for="assertion in paginatedAssertions.data" :key="assertion.id"
                    class="card card-hover p-3 sm:p-4 flex flex-col min-w-0">
                    <button type="button" @click="openAssertion(assertion)"
                        class="block w-full rounded-lg bg-surface-2 p-4 aspect-[5/4] flex items-center justify-center overflow-hidden"
                        :aria-label="`Ver ${assertion.badgeClass.name}`">
                        <img :src="assertion.badgeClass.jsonPayload.image" :alt="assertion.badgeClass.name"
                            class="max-h-full max-w-full object-contain"
                            :class="assertion.isRevoked ? 'opacity-50 grayscale' : ''" />
                    </button>

                    <div class="mt-3 flex-1 flex flex-col gap-1 min-w-0">
                        <h3 class="font-display text-sm font-semibold leading-snug text-ink line-clamp-2">
                            {{ assertion.badgeClass.name }}
                        </h3>
                        <p class="text-xs text-ink-soft line-clamp-1">{{ assertion.badgeClass.issuer?.name }}</p>
                    </div>

                    <div class="mt-3 flex items-center justify-between gap-2 text-xs">
                        <span class="text-ink-soft tabular">{{ formatDate(assertion.issuedOn) }}</span>
                        <span v-if="assertion.isRevoked" class="badge badge-danger">Revocada</span>
                        <span v-else-if="assertion.isPublic" class="font-medium text-teal">Pública</span>
                        <span v-else class="text-ink-soft">Privada</span>
                    </div>

                    <div v-if="!assertion.isRevoked" class="mt-3 pt-3 border-t border-line grid grid-cols-3 gap-1.5">
                        <button
                            type="button"
                            class="btn btn-outline btn-sm !px-0 min-w-0 w-full"
                            :disabled="togglingId === assertion.id"
                            :aria-label="assertion.isPublic ? 'Hacer privada' : 'Hacer pública'"
                            :title="assertion.isPublic ? 'Ocultar del perfil público' : 'Mostrar en perfil público'"
                            @click="toggleVisibility(assertion)"
                        >
                            <Icon :name="assertion.isPublic ? 'material-symbols:visibility-off' : 'material-symbols:visibility'" class="text-[18px] shrink-0" />
                        </button>
                        <button
                            type="button"
                            class="btn btn-outline btn-sm !px-0 min-w-0 w-full"
                            aria-label="Compartir insignia"
                            title="Compartir o verificar"
                            @click="openShare(assertion)"
                        >
                            <Icon name="material-symbols:share" class="text-[18px] shrink-0" />
                        </button>
                        <a
                            :href="`/api/admin/assertions/${assertion.id}/bakedimage`"
                            target="_blank"
                            rel="noopener"
                            class="btn btn-navy btn-sm !px-0 min-w-0 w-full"
                            aria-label="Descargar insignia"
                            title="Descargar imagen de la insignia"
                        >
                            <Icon name="material-symbols:download" class="text-[18px] shrink-0" />
                        </a>
                    </div>
                </article>
            </div>

            <div class="mt-2">
                <AppPagination :meta="paginatedAssertions?.meta" @prev="prevPage" @next="nextPage" />
            </div>
        </template>
    </section>

    <AppModal v-model="shareModalOpen" :title="shareDialog?.badgeClass?.name || 'Compartir insignia'"
        subtitle="Comparte tu insignia, copia su enlace público o verifica su autenticidad">
        <div v-if="shareDialog" class="grid gap-3">
            <a :href="generateShareOnLinkedinUrl(shareDialog)" target="_blank" rel="noopener" class="btn btn-navy btn-block">
                <Icon name="material-symbols:work-outline" class="text-[18px]" />
                Agregar a LinkedIn
            </a>
            <a :href="generateShareOnTwitterUrl(shareDialog)" target="_blank" rel="noopener" class="btn btn-outline btn-block">
                <Icon name="material-symbols:share" class="text-[18px]" />
                Compartir en X / Twitter
            </a>
            <button type="button" @click="copy(assertionPublicUrl(shareDialog), 'Enlace público copiado')" class="btn btn-primary btn-block">
                <Icon name="material-symbols:link" class="text-[18px]" />
                Copiar enlace público
            </button>
            <a href="https://openbadgesvalidator.imsglobal.org/" target="_blank" rel="noopener" class="btn btn-ghost btn-block">
                <Icon name="material-symbols:verified" class="text-[18px]" />
                Verificar autenticidad
            </a>
        </div>
    </AppModal>
</template>
