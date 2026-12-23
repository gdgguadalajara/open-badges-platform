<script setup>
const route = useRoute()

onMounted(() => {
    const raw = typeof route.query.r === 'string' ? route.query.r : '/'
    const safeRedirect = raw.startsWith('/') && !raw.startsWith('//') ? raw : '/'
    return navigateTo(`/api/auth/logout?r=${encodeURIComponent(safeRedirect)}`, { external: true })
})
</script>

<template>
    <div class="grid min-h-[70vh] place-items-center">
        <div class="flex flex-col items-center gap-5">
            <AppLogo :size="56" />
            <div class="flex items-center gap-3 text-ink-soft">
                <span class="spinner"></span>
                <span class="text-sm">Cerrando sesión...</span>
            </div>
        </div>
    </div>
</template>
