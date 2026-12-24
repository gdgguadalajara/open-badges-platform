<script setup>
const { me } = useAuth()

const roleLabel = (role) => ({
    OWNER: 'Propietario',
    ADMIN: 'Administrador',
}[role] || role)

onMounted(() => {
    if (me.value?.memberships?.length === 1 && me.value.memberships[0]?.issuer?.id)
        navigateTo(`/organizations/${me.value.memberships[0].issuer.id}`)
})
</script>

<template>
    <div>
        <div class="page-head">
            <h1 class="page-title">Mis organizaciones</h1>
            <p class="page-sub">Entidades en las que participas como miembro</p>
        </div>

        <div v-if="!me?.memberships?.length" class="card">
            <div class="empty">
                <Icon name="material-symbols:hub" class="text-3xl text-ink-soft" />
                <h3 class="font-display text-lg font-semibold text-ink">Aún no formas parte de una organización</h3>
                <p class="max-w-sm text-sm text-ink-soft">Cuando un propietario te agregue como miembro, aparecerá aquí.</p>
            </div>
        </div>

        <div v-else class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
            <NuxtLink v-for="membership in me?.memberships" :key="membership.id"
                :to="`/organizations/${membership.issuer.id}`" class="card card-pad card-hover group flex flex-col gap-4">
                <div class="flex items-center gap-4">
                    <div class="rounded-xl border border-line-strong bg-surface-2 p-1.5 shrink-0">
                        <img :src="membership.issuer.logoUrl" :alt="`Logo de ${membership.issuer.name}`" class="h-14 w-14 rounded-lg object-contain" />
                    </div>
                    <div class="min-w-0 flex-1">
                        <h2 class="font-display text-lg font-semibold line-clamp-1">{{ membership.issuer.name }}</h2>
                        <span class="badge badge-teal mt-1">{{ roleLabel(membership.role) }}</span>
                    </div>
                    <Icon name="material-symbols:chevron-right" class="text-xl text-ink-soft transition-colors group-hover:text-teal shrink-0" />
                </div>
            </NuxtLink>
        </div>
    </div>
</template>
