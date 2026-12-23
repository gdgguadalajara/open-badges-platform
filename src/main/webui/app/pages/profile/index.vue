<script setup>
import { getApiMeAccountConfirmLinkedEmailsCode, postApiMeAccountLinkedEmails, putApiMeAccount } from '~/services/my-account-resource/my-account-resource'

const { me, fetchMe } = useAuth()
const toast = useToast()
const router = useRouter()
const route = useRoute()

const editNameOpen = ref(false)
const linkEmailOpen = ref(false)
const confirmEmailOpen = ref(false)
const credentialsRef = ref(null)

const profileUrl = computed(() => `${window.location.origin}/u/${me.value?.account?.id}`)

const onEditNameSubmit = (e) => putApiMeAccount({ name: e.target.name.value })
    .then(({ status, data }) => status >= 200 && status < 300 ? Promise.resolve(data) : Promise.reject(data))
    .then(() => fetchMe(true))
    .then(() => e.target.reset())
    .then(() => { editNameOpen.value = false })
    .then(() => toast.success({ title: 'Nombre actualizado' }))
    .catch(err => toast.error({ title: err?.message || 'Error al actualizar el nombre' }))

const onLinkEmailSubmit = (e) => postApiMeAccountLinkedEmails({ email: e.target.email.value })
    .then(({ status, data }) => status >= 200 && status < 300 ? Promise.resolve(data) : Promise.reject(data))
    .then(() => e.target.reset())
    .then(() => { linkEmailOpen.value = false })
    .then(() => toast.success({ title: 'Correo de verificación enviado, revisa tu bandeja de entrada' }))
    .catch(err => toast.error({ title: err?.message || 'Error al vincular el correo' }))

const onConfirmLinkEmailSubmit = (e) => confirmEmail(e.target.code.value)

const confirmEmail = (code) => getApiMeAccountConfirmLinkedEmailsCode(code)
    .then(({ status }) => status == 200 ? Promise.resolve() : Promise.reject())
    .then(() => toast.success({ title: 'Correo verificado. Tus insignias han sido reclamadas.' }))
    .then(() => fetchMe(true))
    .then(() => credentialsRef.value?.refresh())
    .catch(() => toast.error({ title: 'No se pudo verificar el correo. El código podría haber expirado.' }))
    .finally(() => { confirmEmailOpen.value = false })
    .finally(() => router.replace({ query: {} }))

const initials = computed(() => {
    const name = me?.value?.account?.fullName || ''
    return name.split(' ').filter(Boolean).slice(0, 2).map(p => p[0]).join('').toUpperCase()
})

onMounted(() => {
    if (route.query.verify)
        confirmEmail(route.query.verify)
})
</script>

<template>
    <div class="flex flex-col gap-10">
        <div>
            <div class="page-head">
                <h1 class="page-title">Mi perfil</h1>
                <p class="page-sub">Tu identidad, correos vinculados y credenciales verificables en un solo lugar.</p>
            </div>

            <div class="grid grid-cols-1 lg:grid-cols-3 gap-6">
                <!-- Identity card -->
                <div class="card card-pad flex flex-col items-center text-center gap-4 lg:col-span-1">
                    <div class="relative">
                        <span class="flex h-20 w-20 items-center justify-center rounded-2xl bg-gradient-to-br from-[#0e7490] to-[#0b1b33] text-2xl font-bold text-white shadow-card">
                            {{ initials || '?' }}
                        </span>
                        <span class="absolute -bottom-1 -right-1 flex h-6 w-6 items-center justify-center rounded-full bg-success text-white border-2 border-surface">
                            <Icon name="material-symbols:verified" class="text-sm" />
                        </span>
                    </div>
                    <div class="flex flex-col gap-0.5">
                        <h2 class="font-display text-lg font-semibold">{{ me?.account?.fullName }}</h2>
                        <p class="text-sm text-ink-soft">{{ me?.account?.email }}</p>
                    </div>
                    <div class="flex flex-wrap items-center justify-center gap-2 pt-1">
                        <button type="button" class="btn btn-outline btn-sm" @click="editNameOpen = true">
                            <Icon name="material-symbols:edit" class="text-base" />
                            Editar nombre
                        </button>
                        <button v-if="me?.account?.id" type="button" class="btn btn-outline btn-sm"
                            @click="copy(profileUrl, 'Enlace de perfil público copiado')">
                            <Icon name="material-symbols:link" class="text-base" />
                            Copiar perfil
                        </button>
                        <NuxtLink v-if="me?.account?.id" :to="`/u/${me.account.id}`" target="_blank" class="btn btn-ghost btn-sm">
                            <Icon name="material-symbols:open-in-new" class="text-base" />
                            Ver público
                        </NuxtLink>
                    </div>
                </div>

                <!-- Emails -->
                <div class="card card-pad lg:col-span-2 flex flex-col gap-4">
                    <div class="flex items-center justify-between gap-4 flex-wrap">
                        <div>
                            <h2 class="font-display text-lg font-semibold">Correos vinculados</h2>
                            <p class="text-xs text-ink-soft">Vincula correos alternativos para reclamar insignias enviadas a otras direcciones.</p>
                        </div>
                        <div class="flex gap-2 flex-wrap">
                            <button type="button" class="btn btn-primary btn-sm" @click="linkEmailOpen = true">
                                <Icon name="material-symbols:mail" class="text-base" />
                                Vincular correo
                            </button>
                            <button type="button" class="btn btn-outline btn-sm" @click="confirmEmailOpen = true">
                                <Icon name="material-symbols:mark-email-read" class="text-base" />
                                Confirmar código
                            </button>
                        </div>
                    </div>
                    <div class="divider m-0"></div>
                    <ul class="flex flex-col gap-2.5">
                        <li class="flex items-center gap-3 rounded-xl border border-line bg-surface-2 px-4 py-2.5">
                            <Icon name="material-symbols:mail" class="text-lg text-teal shrink-0" />
                            <span class="flex-1 text-sm font-medium truncate">{{ me?.account?.email }}</span>
                            <span class="badge badge-gold shrink-0">Principal</span>
                        </li>
                        <li v-for="email in me?.linkedEmails" :key="email" class="flex items-center gap-3 rounded-xl border border-line bg-surface-2 px-4 py-2.5">
                            <Icon name="material-symbols:mail" class="text-lg text-teal shrink-0" />
                            <span class="flex-1 text-sm font-medium truncate">{{ email }}</span>
                            <span class="badge badge-success shrink-0">Verificado</span>
                        </li>
                        <li v-if="!me?.linkedEmails?.length" class="text-sm text-ink-soft py-1">
                            No tienes correos adicionales vinculados.
                        </li>
                    </ul>
                </div>
            </div>
        </div>

        <!-- Unified credentials gallery -->
        <ProfileMyCredentials ref="credentialsRef" />
    </div>

    <!-- Edit name dialog -->
    <AppModal v-model="editNameOpen" title="Actualizar nombre">
        <form @submit.prevent="onEditNameSubmit" class="flex flex-col gap-5">
            <div class="field">
                <label class="field-label" for="name">Nombre completo</label>
                <input id="name" type="text" name="name" class="input" :value="me?.account?.fullName || ''" required />
            </div>
            <button class="btn btn-primary btn-block">Actualizar</button>
        </form>
    </AppModal>

    <!-- Link email dialog -->
    <AppModal v-model="linkEmailOpen" title="Vincular nuevo correo"
        subtitle="Te enviaremos un código de verificación válido por 15 minutos.">
        <form @submit.prevent="onLinkEmailSubmit" class="flex flex-col gap-5">
            <div class="field">
                <label class="field-label" for="new-email">Correo electrónico</label>
                <input id="new-email" type="email" name="email" class="input" required />
            </div>
            <button class="btn btn-primary btn-block">Enviar verificación</button>
        </form>
    </AppModal>

    <!-- Confirm email dialog -->
    <AppModal v-model="confirmEmailOpen" title="Código de confirmación"
        subtitle="Pega el código que recibiste en tu correo electrónico.">
        <form @submit.prevent="onConfirmLinkEmailSubmit" class="flex flex-col gap-5">
            <div class="field">
                <label class="field-label" for="code">Código</label>
                <input id="code" type="text" name="code" class="input font-mono" required />
            </div>
            <button class="btn btn-primary btn-block">Confirmar</button>
        </form>
    </AppModal>
</template>
