<script setup>
import { getApiMeAccountConfirmLinkedEmailsCode, postApiMeAccountLinkedEmails } from '~/services/my-account-resource/my-account-resource'

const { me, fetchMe } = useAuth()
const toast = useToast()
const router = useRouter()
const route = useRoute()

const initialized = ref(false)
const savingProfile = ref(false)
const linkEmailOpen = ref(false)
const confirmEmailOpen = ref(false)
const linkingEmail = ref(false)
const confirmingCode = ref(false)

const avatarBase64 = ref(null)
const removeAvatar = ref(false)

const form = reactive({
    name: '',
    jobTitle: '',
    company: '',
    websiteUrl: '',
    githubUrl: '',
    gitlabUrl: '',
    linkedinUrl: '',
    stackoverflowUrl: '',
    xUrl: '',
})

const currentAvatarUrl = computed(() =>
    me.value?.account?.avatarImageId ? `/api/storage/images/${me.value.account.avatarImageId}` : null
)

watchEffect(() => {
    const acc = me.value?.account
    if (acc && !initialized.value) {
        form.name = acc.fullName || ''
        form.jobTitle = acc.jobTitle || ''
        form.company = acc.company || ''
        form.websiteUrl = acc.websiteUrl || ''
        form.githubUrl = acc.githubUrl || ''
        form.gitlabUrl = acc.gitlabUrl || ''
        form.linkedinUrl = acc.linkedinUrl || ''
        form.stackoverflowUrl = acc.stackoverflowUrl || ''
        form.xUrl = acc.xUrl || ''
        initialized.value = true
    }
})

const onAvatarUpdated = (dataUrl) => {
    avatarBase64.value = dataUrl
    if (dataUrl) removeAvatar.value = false
}

const onAvatarRemoved = () => {
    avatarBase64.value = null
    removeAvatar.value = true
}

const onSaveProfile = async () => {
    if (!form.name.trim()) return
    savingProfile.value = true
    try {
        const res = await fetch('/api/me/account', {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                name: form.name.trim(),
                jobTitle: form.jobTitle.trim() || null,
                company: form.company.trim() || null,
                websiteUrl: form.websiteUrl.trim() || null,
                githubUrl: form.githubUrl.trim() || null,
                gitlabUrl: form.gitlabUrl.trim() || null,
                linkedinUrl: form.linkedinUrl.trim() || null,
                stackoverflowUrl: form.stackoverflowUrl.trim() || null,
                xUrl: form.xUrl.trim() || null,
                avatarBase64: avatarBase64.value || null,
                removeAvatar: removeAvatar.value,
            }),
        })
        const data = await res.json().catch(() => ({}))
        if (!res.ok) throw data
        avatarBase64.value = null
        removeAvatar.value = false
        await fetchMe(true)
        toast.success({ title: 'Perfil actualizado' })
    } catch (err) {
        toast.error({ title: err?.message || 'Error al actualizar el perfil' })
    } finally {
        savingProfile.value = false
    }
}

const onLinkEmailSubmit = async (e) => {
    const emailForm = e.target
    linkingEmail.value = true
    try {
        const { status, data } = await postApiMeAccountLinkedEmails({ email: emailForm.email.value })
        if (status < 200 || status >= 300) throw data
        emailForm.reset()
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
        toast.success({ title: 'Correo verificado. Tus insignias han sido reclamadas' })
        await fetchMe(true)
    } catch {
        toast.error({ title: 'No se pudo verificar el correo. El código podría haber expirado' })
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
                <Icon name="material-symbols:arrow-back" class="text-[18px]" />
                Volver a mi perfil
            </NuxtLink>
            <div class="page-head mb-0">
                <h1 class="page-title">Configuración</h1>
                <p class="page-sub">Edita la información visible en tu perfil y gestiona tus correos electrónicos</p>
            </div>
        </div>

        <!-- Profile form -->
        <form @submit.prevent="onSaveProfile" class="card card-pad flex flex-col gap-6">
            <div>
                <h2 class="font-display text-lg font-semibold">Perfil</h2>
                <p class="text-sm text-ink-soft">Esta información aparecerá en tu perfil público y en tus insignias</p>
            </div>

            <!-- Avatar -->
            <div class="field">
                <span class="field-label">Foto de perfil</span>
                <OrganizationsBadgeImageUploader
                    mode="avatar"
                    :initial-url="removeAvatar ? null : currentAvatarUrl"
                    @update:image="onAvatarUpdated"
                    @remove="onAvatarRemoved"
                />
            </div>

            <!-- Identity -->
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div class="field sm:col-span-2">
                    <label class="field-label" for="settings-name">Nombre completo *</label>
                    <input id="settings-name" v-model="form.name" type="text" class="input" maxlength="255" required />
                </div>
                <div class="field">
                    <label class="field-label" for="settings-job">Puesto</label>
                    <input id="settings-job" v-model="form.jobTitle" type="text" class="input" maxlength="120" placeholder="Ej. Ingeniería de software" />
                </div>
                <div class="field">
                    <label class="field-label" for="settings-company">Empresa u organización</label>
                    <input id="settings-company" v-model="form.company" type="text" class="input" maxlength="120" placeholder="Ej. Mi organización" />
                </div>
            </div>

            <!-- Links -->
            <div class="border-t border-line pt-5 flex flex-col gap-4">
                <div>
                    <h3 class="font-display text-base font-semibold">Enlaces</h3>
                    <p class="text-xs text-ink-soft">Agrega enlaces a tu sitio web o perfiles profesionales</p>
                </div>

                <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div class="field">
                        <label class="field-label" for="link-website">Sitio web</label>
                        <input id="link-website" v-model="form.websiteUrl" type="url" class="input" maxlength="255" placeholder="https://tusitio.dev" />
                    </div>
                    <div class="field">
                        <label class="field-label" for="link-github">GitHub</label>
                        <input id="link-github" v-model="form.githubUrl" type="url" class="input" maxlength="255" placeholder="https://github.com/usuario" />
                    </div>
                    <div class="field">
                        <label class="field-label" for="link-gitlab">GitLab</label>
                        <input id="link-gitlab" v-model="form.gitlabUrl" type="url" class="input" maxlength="255" placeholder="https://gitlab.com/usuario" />
                    </div>
                    <div class="field">
                        <label class="field-label" for="link-linkedin">LinkedIn</label>
                        <input id="link-linkedin" v-model="form.linkedinUrl" type="url" class="input" maxlength="255" placeholder="https://linkedin.com/in/usuario" />
                    </div>
                    <div class="field">
                        <label class="field-label" for="link-so">Stack Overflow</label>
                        <input id="link-so" v-model="form.stackoverflowUrl" type="url" class="input" maxlength="255" placeholder="https://stackoverflow.com/users/..." />
                    </div>
                    <div class="field">
                        <label class="field-label" for="link-x">X</label>
                        <input id="link-x" v-model="form.xUrl" type="url" class="input" maxlength="255" placeholder="https://x.com/usuario" />
                    </div>
                </div>
            </div>

            <div class="flex justify-end pt-2 border-t border-line">
                <button class="btn btn-primary" :disabled="savingProfile">
                    <span v-if="savingProfile" class="spinner"></span>
                    <template v-else>Guardar cambios</template>
                </button>
            </div>
        </form>

        <!-- Linked emails -->
        <div class="card card-pad flex flex-col gap-4">
            <div class="flex items-center justify-between gap-4 flex-wrap">
                <div>
                    <h2 class="font-display text-lg font-semibold">Correos vinculados</h2>
                    <p class="text-sm text-ink-soft">Vincula correos alternativos para reunir insignias enviadas a otras direcciones</p>
                </div>
                <div class="flex gap-2 flex-wrap">
                    <button type="button" class="btn btn-primary btn-sm" @click="linkEmailOpen = true">
                        <Icon name="material-symbols:mail" class="text-[18px]" />
                        Vincular correo
                    </button>
                    <button type="button" class="btn btn-outline btn-sm" @click="confirmEmailOpen = true">
                        <Icon name="material-symbols:mark-email-read" class="text-[18px]" />
                        Confirmar código
                    </button>
                </div>
            </div>
            <div class="divider m-0"></div>
            <ul class="flex flex-col gap-2.5">
                <li class="flex items-center gap-3 rounded-xl border border-line bg-surface-2 px-4 py-3">
                    <Icon name="material-symbols:mail" class="text-[18px] text-ink-soft shrink-0" />
                    <span class="flex-1 text-sm font-medium truncate">{{ me?.account?.email }}</span>
                    <span class="badge badge-gold shrink-0">Principal</span>
                </li>
                <li v-for="email in me?.linkedEmails" :key="email" class="flex items-center gap-3 rounded-xl border border-line bg-surface-2 px-4 py-3">
                    <Icon name="material-symbols:mail" class="text-[18px] text-ink-soft shrink-0" />
                    <span class="flex-1 text-sm font-medium truncate">{{ email }}</span>
                    <span class="badge badge-success shrink-0">Verificado</span>
                </li>
                <li v-if="!me?.linkedEmails?.length" class="text-sm text-ink-soft py-1">
                    No tienes correos adicionales vinculados
                </li>
            </ul>
        </div>
    </div>

    <AppModal v-model="linkEmailOpen" title="Vincular nuevo correo"
        subtitle="Te enviaremos un código de verificación válido por 15 minutos">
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
        subtitle="Pega el código que recibiste en tu correo electrónico">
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
