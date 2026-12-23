<script setup>
import { postApiAuthRegister } from '~/services/authentication-resource/authentication-resource';

const { meResponse, fetchMe } = useAuth()
const toast = useToast()
const submitting = ref(false)

watchEffect(() => {
    if (meResponse.value?.status === 200)
        navigateTo('/profile')
})

const onCreateAccountSubmit = async (e) => {
    submitting.value = true
    try {
        const { data, status } = await postApiAuthRegister({
            name: e.target.name.value,
            acceptedLegal: e.target.legal.checked,
        })
        if (status < 200 || status >= 300)
            throw data
        await fetchMe(true)
        let target = '/profile'
        try {
            const stored = sessionStorage.getItem('obp-return-to') || ''
            if (stored.startsWith('/') && !stored.startsWith('//')) {
                sessionStorage.removeItem('obp-return-to')
                target = stored
            }
        } catch {
            // ignore
        }
        await navigateTo(target)
    } catch (err) {
        toast.error({ title: err?.message || 'No se pudo completar el registro' })
    } finally {
        submitting.value = false
    }
}
</script>

<template>
    <div class="grid min-h-[70vh] place-items-center">
        <div class="w-full max-w-lg">
            <div class="flex flex-col items-center text-center mb-8">
                <AppLogo :size="56" class="mb-4" />
                <h1 class="font-display text-3xl font-semibold tracking-tight">Completa tu registro</h1>
                <p class="mt-2 text-ink-soft">Confirma tu nombre para reclamar y gestionar tus credenciales digitales.</p>
            </div>
            <div class="card card-pad">
                <form @submit.prevent="onCreateAccountSubmit" class="flex flex-col gap-5">
                    <div class="field">
                        <label class="field-label" for="name">Nombre completo *</label>
                        <input id="name" type="text" name="name" class="input" autocomplete="name" required />
                    </div>
                    <label class="flex items-start gap-3 rounded-xl border border-line bg-surface-2 p-4 cursor-pointer">
                        <input type="checkbox" name="legal" class="mt-0.5 h-4 w-4 accent-[var(--teal)]" required />
                        <span class="text-sm text-ink-soft">
                            He leído la <NuxtLink to="/privacy" target="_blank" class="link">política de privacidad</NuxtLink>
                            y acepto los <NuxtLink to="/terms" target="_blank" class="link">términos y condiciones</NuxtLink>.
                        </span>
                    </label>
                    <button class="btn btn-primary btn-block btn-lg" :disabled="submitting">
                        <span v-if="submitting" class="spinner"></span>
                        <template v-else>
                            Crear cuenta
                        </template>
                    </button>
                </form>
            </div>
        </div>
    </div>
</template>
