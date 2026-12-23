<script setup>
import { getApiMeAccountConfirmLinkedEmailsCode, postApiMeAccountLinkedEmails, putApiMeAccount } from '~/services/my-account-resource/my-account-resource'

const { me, fetchMe } = useAuth()
const toast = useToast()
const router = useRouter()
const route = useRoute()

const fullName = ref('')
const savingName = ref(false)
const linkEmailOpen = ref(false)
const confirmEmailOpen = ref(false)
const linkingEmail = ref(false)
const confirmingCode = ref(false)

watchEffect(() => {
    if (me.value?.account?.fullName && !fullName.value)
        fullName.value = me.value.account.fullName
})

const onSaveName = async () => {
    if (!fullName.value.trim()) return
    savingName.value = true
    try {
        const { status, data } = await putApiMeAccount({ name: fullName.value.trim() })
        if (status < 200 || status >= 300) throw data
        await fetchMe(true)
        toast.success({ title: 'Nombre actualizado' })
    } catch (err) {
        toast.error({ title: err?.message || 'Error al actualizar el nombre' })
    } finally {
        savingName.value = false
    }
}

const onLinkEmailSubmit = async (e) => {
    const form = e.target
    linkingEmail.value = true
    try {
        const { status, data } = await postApiMeAccountLinkedEmails({ email: form.email.value })
        if (status < 200 || status >= 300) throw data
        form.reset()
        linkEmailOpen.value = false
        toast.success({ title: 'Correo de verificación enviado, revisa tu bandeja de entrada' })
    } catch (err) {
        toast.error({ title: err?.message || 'Error al vincular el correo' })
    } finally {
        linkingEmail.value = false
    }
}

const confirmEmail = async (code) => {
    confirmingCode.value = true
    try {
        const { status } = await getApiMeAccountConfirmLinkedEmailsCode(code)
        if (status !== 200) throw new Error()
        toast.success({ title: 'Correo verificado. Tus insignias han sido reclamadas.' })
        await fetchMe(true)
    } catch {
        toast.error({ title: 'No se pudo verificar el correo. El código podría haber expirado.' })
    } finally {
        confirmingCode.value = false
        confirmEmailOpen.value = false
        router.replace({ query: {} })
    }
}

const onConfirmLinkEmailSubmit = (e) => confirmEmail(e.target.code.value)

onMounted(() => {
    if (route.query.verify)
        confirmEmail(route.query.verify)
})
</script>

<template>
    <div class="max-w-3xl flex flex-col gap-6">
        <div>
            <NuxtLink to="/profile" class="link inline-flex items-center gap-1 text-sm mb-4">
                <Icon name="material-symbols:arrow-back" class="text-lg" />
                Volver a mi perfil
            </NuxtLink>
            <div class="page-head mb-0">
                <h1 class="page-title">Configuración</h1>
                <p class="page-sub">Administra tu nombre visible y los correos electrónicos asociados a tu cuenta.</p>
            </div>
        </div>

        <!-- Account name -->
        <div class="card card-pad flex flex-col gap-4">
            <div>
                <h2 class="font-display text-lg font-semibold">Datos de cuenta</h2>
                <p class="text-sm text-ink-soft">Este nombre aparecerá en tus certificados verificables y en tu perfil público.</p>
            </div>
            <form @submit.prevent="onSaveName" class="flex flex-col sm:flex-row items-stretch sm:items-end gap-3">
                <div class="field flex-1">
                    <label class="field-label" for="settings-name">Nombre completo</label>
                    <input id="settings-name" v-model="fullName" type="text" class="input" required />
                </div>
                <button class="btn btn-primary shrink-0" :disabled="savingName">
                    <span v-if="savingName" class="spinner"></span>
                    <template v-else>Guardar nombre</template>
                </button>
            </form>
        </div>

        <!-- Linked emails -->
        <div class="card card-pad flex flex-col gap-4">
            <div class="flex items-center justify-between gap-4 flex-wrap">
                <div>
                    <h2 class="font-display text-lg font-semibold">Correos vinculados</h2>
                    <p class="text-sm text-ink-soft">Vincula correos alternativos (universitario o laboral) para unificar insignias enviadas a otras direcciones.</p>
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
                <li class="flex items-center gap-3 rounded-xl border border-line bg-surface-2 px-4 py-3">
                    <Icon name="material-symbols:mail" class="text-lg text-teal shrink-0" />
                    <span class="flex-1 text-sm font-medium truncate">{{ me?.account?.email }}</span>
                    <span class="badge badge-gold shrink-0">Principal</span>
                </li>
                <li v-for="email in me?.linkedEmails" :key="email" class="flex items-center gap-3 rounded-xl border border-line bg-surface-2 px-4 py-3">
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

    <AppModal v-model="linkEmailOpen" title="Vincular nuevo correo"
        subtitle="Te enviaremos un código de verificación válido por 15 minutos.">
        <form @submit.prevent="onLinkEmailSubmit" class="flex flex-col gap-5">
            <div class="field">
                <label class="field-label" for="new-email">Correo electrónico</label>
                <input id="new-email" type="email" name="email" class="input" required />
            </div>
            <button class="btn btn-primary btn-block" :disabled="linkingEmail">
                <span v-if="linkingEmail" class="spinner"></span>
                <template v-else>Enviar verificación</template>
            </button>
        </form>
    </AppModal>

    <AppModal v-model="confirmEmailOpen" title="Código de confirmación"
        subtitle="Pega el código que recibiste en tu correo electrónico.">
        <form @submit.prevent="onConfirmLinkEmailSubmit" class="flex flex-col gap-5">
            <div class="field">
                <label class="field-label" for="code">Código</label>
                <input id="code" type="text" name="code" class="input font-mono" required />
            </div>
            <button class="btn btn-primary btn-block" :disabled="confirmingCode">
                <span v-if="confirmingCode" class="spinner"></span>
                <template v-else>Confirmar</template>
            </button>
        </form>
    </AppModal>
</template>
