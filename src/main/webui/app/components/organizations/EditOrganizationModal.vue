<script setup lang="ts">
const props = defineProps<{
    issuer: {
        id: string
        name: string
        description: string
        url: string
        email: string
        logoUrl: string
    }
}>()

const emit = defineEmits(['updated'])
const toast = useToast()

const open = ref(false)
const submitting = ref(false)
const logoBase64 = ref<string | null>(null)
const form = reactive({
    name: '',
    description: '',
    url: '',
    email: '',
    logoUrl: '',
})

const openModal = () => {
    form.name = props.issuer.name || ''
    form.description = props.issuer.description || ''
    form.url = props.issuer.url || ''
    form.email = props.issuer.email || ''
    form.logoUrl = props.issuer.logoUrl || ''
    logoBase64.value = null
    open.value = true
}

const onSubmit = async () => {
    submitting.value = true
    try {
        const res = await fetch(`/api/v2/issuers/${props.issuer.id}`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                name: form.name,
                description: form.description,
                url: form.url,
                email: form.email,
                logoUrl: logoBase64.value ? undefined : form.logoUrl,
                logoBase64: logoBase64.value || undefined,
            }),
        })
        const data = await res.json().catch(() => ({}))
        if (!res.ok)
            throw data
        toast.success({ title: 'Organización actualizada' })
        open.value = false
        emit('updated')
    } catch (err: any) {
        toast.error({ title: err?.message || 'Error al actualizar la organización' })
    } finally {
        submitting.value = false
    }
}
</script>

<template>
    <button type="button" class="btn btn-outline btn-sm" @click="openModal">
        <Icon name="material-symbols:edit" class="text-lg" />
        Editar organización
    </button>

    <AppModal v-model="open" title="Editar organización" size="lg"
        subtitle="Los cambios regeneran el perfil Open Badges 2.0 conservando el mismo identificador.">
        <form @submit.prevent="onSubmit" class="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div class="field md:col-span-2">
                <label class="field-label">Cambiar logotipo (opcional)</label>
                <OrganizationsBadgeImageUploader mode="logo" @update:image="logoBase64 = $event" />
            </div>

            <div class="field">
                <label class="field-label" for="edit-org-name">Nombre *</label>
                <input id="edit-org-name" v-model="form.name" type="text" class="input" required />
            </div>
            <div class="field">
                <label class="field-label" for="edit-org-url">Sitio web *</label>
                <input id="edit-org-url" v-model="form.url" type="url" class="input" required />
            </div>
            <div class="field">
                <label class="field-label" for="edit-org-email">Correo de contacto *</label>
                <input id="edit-org-email" v-model="form.email" type="email" class="input" required />
            </div>
            <div class="field">
                <label class="field-label" for="edit-org-logo-url">URL del logotipo</label>
                <input id="edit-org-logo-url" v-model="form.logoUrl" type="url" class="input" :disabled="Boolean(logoBase64)" />
            </div>
            <div class="field md:col-span-2">
                <label class="field-label" for="edit-org-desc">Descripción *</label>
                <textarea id="edit-org-desc" v-model="form.description" class="textarea" rows="3" required></textarea>
            </div>

            <div class="md:col-span-2 flex justify-end gap-3 pt-2">
                <button type="button" class="btn btn-ghost" @click="open = false">Cancelar</button>
                <button class="btn btn-primary" :disabled="submitting">
                    <span v-if="submitting" class="spinner"></span>
                    <template v-else>Guardar cambios</template>
                </button>
            </div>
        </form>
    </AppModal>
</template>
