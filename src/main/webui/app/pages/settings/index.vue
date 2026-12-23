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
    githubHandle: '',
    gitlabHandle: '',
    linkedinHandle: '',
    stackoverflowHandle: '',
    xHandle: '',
})

const currentAvatarUrl = computed(() =>
    me.value?.account?.avatarImageId ? `/api/storage/images/${me.value.account.avatarImageId}` : null
)

const extractHandle = (rawUrl, stripPrefix = '') => {
    if (!rawUrl) return ''
    try {
        const u = new URL(rawUrl)
        let path = u.pathname.replace(/^\/+|\/+$/g, '')
        if (stripPrefix && path.toLowerCase().startsWith(stripPrefix))
            path = path.slice(stripPrefix.length)
        return path
    } catch {
        return rawUrl
    }
}

watchEffect(() => {
    const acc = me.value?.account
    if (acc && !initialized.value) {
        form.name = acc.fullName || ''
        form.jobTitle = acc.jobTitle || ''
        form.company = acc.company || ''
        form.websiteUrl = acc.websiteUrl || ''
        form.githubHandle = extractHandle(acc.githubUrl)
        form.gitlabHandle = extractHandle(acc.gitlabUrl)
        form.linkedinHandle = extractHandle(acc.linkedinUrl, 'in/')
        form.stackoverflowHandle = extractHandle(acc.stackoverflowUrl, 'users/')
        form.xHandle = extractHandle(acc.xUrl)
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
                githubUrl: form.githubHandle.trim() || null,
                gitlabUrl: form.gitlabHandle.trim() || null,
                linkedinUrl: form.linkedinHandle.trim() || null,
                stackoverflowUrl: form.stackoverflowHandle.trim() || null,
                xUrl: form.xHandle.trim() || null,
                avatarBase64: avatarBase64.value || null,
                removeAvatar: removeAvatar.value,
            }),
        })
        const data = await res.json().catch(() => ({}))
        if (!res.ok) throw data
        avatarBase64.value = null
        removeAvatar.value = false
        initialized.value = false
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
                    <p class="text-xs text-ink-soft">Escribe solo tu nombre de usuario (o pega el enlace completo)</p>
                </div>

                <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <!-- Website -->
                    <div class="field sm:col-span-2">
                        <label class="field-label" for="link-website">Sitio web</label>
                        <div class="flex items-center rounded-xl border border-line-strong bg-surface focus-within:border-teal transition-colors overflow-hidden">
                            <span class="flex items-center pl-3 text-ink-soft shrink-0">
                                <Icon name="material-symbols:language" class="text-[18px]" />
                            </span>
                            <input id="link-website" v-model="form.websiteUrl" type="url"
                                class="w-full bg-transparent px-3 py-2.5 text-sm text-ink placeholder:text-ink-soft/60 focus:outline-none"
                                maxlength="255" placeholder="https://tusitio.dev" />
                        </div>
                    </div>

                    <!-- GitHub -->
                    <div class="field">
                        <label class="field-label" for="link-github">github.com</label>
                        <div class="flex items-center rounded-xl border border-line-strong bg-surface focus-within:border-teal transition-colors overflow-hidden">
                            <span class="flex items-center pl-3 text-ink-soft shrink-0">
                                <svg class="h-[18px] w-[18px]" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                                    <path d="M12 2C6.477 2 2 6.484 2 12.017c0 4.425 2.865 8.18 6.839 9.504.5.092.682-.217.682-.483 0-.237-.008-.868-.013-1.703-2.782.605-3.369-1.343-3.369-1.343-.454-1.158-1.11-1.466-1.11-1.466-.908-.62.069-.608.069-.608 1.003.07 1.53 1.032 1.53 1.032.892 1.53 2.341 1.088 2.91.832.092-.647.35-1.088.636-1.338-2.22-.253-4.555-1.113-4.555-4.951 0-1.093.39-1.988 1.029-2.688-.103-.253-.446-1.272.098-2.65 0 0 .84-.27 2.75 1.026A9.564 9.564 0 0 1 12 6.844a9.59 9.59 0 0 1 2.504.337c1.909-1.296 2.747-1.027 2.747-1.027.546 1.379.202 2.398.1 2.651.64.7 1.028 1.595 1.028 2.688 0 3.848-2.339 4.695-4.566 4.943.359.309.678.92.678 1.855 0 1.338-.012 2.419-.012 2.747 0 .268.18.58.688.482A10.02 10.02 0 0 0 22 12.017C22 6.484 17.522 2 12 2Z" />
                                </svg>
                            </span>
                            <input id="link-github" v-model="form.githubHandle" type="text"
                                class="w-full bg-transparent px-3 py-2.5 text-sm text-ink placeholder:text-ink-soft/60 focus:outline-none"
                                maxlength="120" placeholder="usuario" />
                        </div>
                    </div>

                    <!-- GitLab -->
                    <div class="field">
                        <label class="field-label" for="link-gitlab">gitlab.com</label>
                        <div class="flex items-center rounded-xl border border-line-strong bg-surface focus-within:border-teal transition-colors overflow-hidden">
                            <span class="flex items-center pl-3 text-ink-soft shrink-0">
                                <svg class="h-[18px] w-[18px]" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                                    <path d="M22.65 14.39 12 22.13 1.35 14.39a.84.84 0 0 1-.3-.94l1.22-3.78 2.44-7.51a.42.42 0 0 1 .82 0l2.44 7.51h8.06l2.44-7.51a.42.42 0 0 1 .82 0l2.44 7.51 1.22 3.78a.84.84 0 0 1-.3.94Z" />
                                </svg>
                            </span>
                            <input id="link-gitlab" v-model="form.gitlabHandle" type="text"
                                class="w-full bg-transparent px-3 py-2.5 text-sm text-ink placeholder:text-ink-soft/60 focus:outline-none"
                                maxlength="120" placeholder="usuario" />
                        </div>
                    </div>

                    <!-- LinkedIn -->
                    <div class="field">
                        <label class="field-label" for="link-linkedin">linkedin.com</label>
                        <div class="flex items-center rounded-xl border border-line-strong bg-surface focus-within:border-teal transition-colors overflow-hidden">
                            <span class="flex items-center pl-3 text-ink-soft shrink-0">
                                <svg class="h-[18px] w-[18px]" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                                    <path d="M19 3a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h14m-.5 15.5v-5.3a3.26 3.26 0 0 0-3.26-3.26c-.85 0-1.84.52-2.28 1.3v-1.11h-2.79v8.37h2.79v-4.93c0-.77.62-1.4 1.39-1.4a1.4 1.4 0 0 1 1.4 1.4v4.93h2.75M6.88 8.56a1.68 1.68 0 0 0 1.68-1.68c0-.93-.75-1.69-1.68-1.69a1.69 1.69 0 0 0-1.69 1.69c0 .93.76 1.68 1.69 1.68m1.39 9.94v-8.37H5.5v8.37h2.77Z" />
                                </svg>
                            </span>
                            <input id="link-linkedin" v-model="form.linkedinHandle" type="text"
                                class="w-full bg-transparent px-3 py-2.5 text-sm text-ink placeholder:text-ink-soft/60 focus:outline-none"
                                maxlength="120" placeholder="usuario" />
                        </div>
                    </div>

                    <!-- Stack Overflow -->
                    <div class="field">
                        <label class="field-label" for="link-so">stackoverflow.com</label>
                        <div class="flex items-center rounded-xl border border-line-strong bg-surface focus-within:border-teal transition-colors overflow-hidden">
                            <span class="flex items-center pl-3 text-ink-soft shrink-0">
                                <svg class="h-[18px] w-[18px]" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                                    <path d="M17.36 20.2v-5.38h1.79V22H3v-7.18h1.8v5.38h12.56ZM6.77 14.32l.37-1.76 8.79 1.85-.37 1.76-8.79-1.85Zm1.16-4.21.76-1.61 8.14 3.78-.76 1.62-8.14-3.79Zm2.26-3.99 1.15-1.38 6.9 5.76-1.15 1.37-6.9-5.75Zm4.45-4.25L20 9.08l-1.44 1.07-5.36-7.21 1.44-1.07ZM6.59 18.41v-1.8h8.98v1.8H6.59Z" />
                                </svg>
                            </span>
                            <input id="link-so" v-model="form.stackoverflowHandle" type="text"
                                class="w-full bg-transparent px-3 py-2.5 text-sm text-ink placeholder:text-ink-soft/60 focus:outline-none"
                                maxlength="120" placeholder="id/usuario" />
                        </div>
                    </div>

                    <!-- X -->
                    <div class="field">
                        <label class="field-label" for="link-x">x.com</label>
                        <div class="flex items-center rounded-xl border border-line-strong bg-surface focus-within:border-teal transition-colors overflow-hidden">
                            <span class="flex items-center pl-3 text-ink-soft shrink-0">
                                <svg class="h-[18px] w-[18px]" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                                    <path d="M18.244 2.25h3.308l-7.227 8.26 8.502 11.24H16.17l-5.214-6.817L4.99 21.75H1.68l7.73-8.835L1.254 2.25H8.08l4.713 6.231zm-1.161 17.52h1.833L7.084 4.126H5.117z" />
                                </svg>
                            </span>
                            <input id="link-x" v-model="form.xHandle" type="text"
                                class="w-full bg-transparent px-3 py-2.5 text-sm text-ink placeholder:text-ink-soft/60 focus:outline-none"
                                maxlength="120" placeholder="usuario" />
                        </div>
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
