<script setup>
onMounted(() => {
    navigateTo('/profile', { replace: true })
})
</script>

<template>
    <div class="grid min-h-[50vh] place-items-center">
        <div class="flex items-center gap-3 text-ink-soft">
            <span class="spinner"></span>
            <span class="text-sm">Redirigiendo a tu perfil...</span>
        </div>
    </div>
</template>
