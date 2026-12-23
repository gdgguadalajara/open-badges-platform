<script setup lang="ts">
import {
    patchApiV2IssuersIssuerUuidBadgesBadgeClassUuidAssertionsAssertionUuidUnrevoke,
} from '~/services/issuer-assertion-resource/issuer-assertion-resource'

const props = defineProps({
    issuerUuid: { type: String, required: true },
    badgeClassUuid: { type: String, required: true },
    assertionUuid: { type: String, required: true },
    isRevoked: { type: Boolean, default: false },
})
const emit = defineEmits(['updated'])

const toast = useToast()
const open = ref(false)
const reason = ref('')
const notifyRecipient = ref(false)
const loading = ref(false)

const openDialog = () => {
    reason.value = ''
    notifyRecipient.value = false
    open.value = true
}

const submitRevoke = async () => {
    if (reason.value.trim().length < 5) {
        toast.error({ title: 'El motivo debe tener al menos 5 caracteres' })
        return
    }
    loading.value = true
    try {
        const res = await fetch(
            `/api/v2/issuers/${props.issuerUuid}/badges/${props.badgeClassUuid}/assertions/${props.assertionUuid}/revoke`,
            {
                method: 'PATCH',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    reason: reason.value.trim(),
                    notifyRecipient: notifyRecipient.value,
                }),
            },
        )
        const data = await res.json().catch(() => ({}))
        if (!res.ok)
            throw data
        toast.success({ title: 'Credencial revocada' })
        open.value = false
        emit('updated')
    } catch (err: any) {
        toast.error({ title: err?.message || 'Error al revocar la credencial' })
    } finally {
        loading.value = false
    }
}

const submitUnrevoke = () => {
    loading.value = true
    patchApiV2IssuersIssuerUuidBadgesBadgeClassUuidAssertionsAssertionUuidUnrevoke(
        props.issuerUuid, props.badgeClassUuid, props.assertionUuid)
        .then(({ status }) => status == 200 ? Promise.resolve() : Promise.reject())
        .then(_ => toast.success({ title: 'Credencial restaurada' }))
        .then(_ => emit('updated'))
        .catch(_ => toast.error({ title: 'Error al restaurar la credencial' }))
        .finally(() => loading.value = false)
}
</script>

<template>
    <button v-if="!isRevoked" class="btn btn-outline btn-sm text-danger" :aria-label="'Revocar credencial'" @click="openDialog">
        <Icon name="material-symbols:block" class="text-lg" />
        Revocar
    </button>
    <button v-else class="btn btn-outline btn-sm" :aria-label="'Restaurar credencial'" @click="submitUnrevoke" :disabled="loading">
        <span v-if="loading" class="spinner"></span>
        <template v-else>
            <Icon name="material-symbols:refresh" class="text-lg" />
            Restaurar
        </template>
    </button>

    <AppModal v-model="open" title="Revocar credencial"
        subtitle="Esta acción marcará la credencial como revocada, la retirará del perfil público y quedará registrada en auditoría.">
        <form @submit.prevent="submitRevoke" class="flex flex-col gap-5">
            <div class="field">
                <label class="field-label" for="revoke-reason">Motivo * (mín. 5 caracteres)</label>
                <textarea id="revoke-reason" v-model="reason" class="textarea" rows="3" minlength="5" maxlength="255"
                    placeholder="Describe el motivo de la revocación" required></textarea>
            </div>
            <label class="flex items-start gap-3 rounded-xl border border-line bg-surface-2 p-3.5 cursor-pointer">
                <input type="checkbox" v-model="notifyRecipient" class="mt-0.5 h-4 w-4 accent-[var(--teal)]" />
                <span class="text-sm text-ink-soft">
                    Notificar por correo electrónico al destinatario (si su dirección está disponible).
                </span>
            </label>
            <div class="flex justify-end gap-3">
                <button type="button" class="btn btn-ghost" @click="open = false">Cancelar</button>
                <button class="btn btn-danger" :disabled="loading">
                    <span v-if="loading" class="spinner"></span>
                    <template v-else>
                        <Icon name="material-symbols:block" class="text-lg" />
                        Revocar
                    </template>
                </button>
            </div>
        </form>
    </AppModal>
</template>
