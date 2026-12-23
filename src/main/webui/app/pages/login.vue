<script setup>
const route = useRoute()
const { meResponse } = useAuth()

const resolveSafeRedirect = () => {
    const raw = typeof route.query.r === 'string' ? route.query.r : ''
    if (raw.startsWith('/') && !raw.startsWith('//'))
        return raw
    try {
        const stored = sessionStorage.getItem('obp-return-to') || ''
        if (stored.startsWith('/') && !stored.startsWith('//')) {
            sessionStorage.removeItem('obp-return-to')
            return stored
        }
    } catch {
        // ignore
    }
    return '/profile'
}

watchEffect(() => {
    const status = meResponse.value?.status
    if (!status) return
    if (status === 200)
        return navigateTo(resolveSafeRedirect())
    if ((status >= 300 && status <= 399) || status === 401)
        return navigateTo(`/api/auth/login`, { external: true })
    if (status === 404)
        return navigateTo('/register')
})
</script>

<template>
    <div class="grid min-h-[70vh] place-items-center">
        <div class="flex flex-col items-center gap-5">
            <AppLogo :size="56" />
            <div class="flex items-center gap-3 text-ink-soft">
                <span class="spinner"></span>
                <span class="text-sm">Redirigiendo...</span>
            </div>
        </div>
    </div>
</template>
