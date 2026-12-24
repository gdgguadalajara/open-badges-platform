<script setup>
import { MemberRole } from '~/models/memberRole'
import { getApiV2IssuersIssuerUuidMembers } from '~/services/issuer-resource/issuer-resource'
import { deleteApiMembershipsIssuersIssuerUuidAccountsAccountUuid } from '~/services/membership-resource/membership-resource'

const toast = useToast()
const { issuerUuid } = defineProps(['issuerUuid'])
const { me, fetchMe } = useAuth()

const { params, setParam } = useParams('issuerMembers-' + issuerUuid, { page: 1, sort: 'name' })
const { data: paginatedMembers, status, refresh } = useLazyAsyncData(
    'issuerMembersList-' + issuerUuid,
    () => getApiV2IssuersIssuerUuidMembers(issuerUuid, params.value),
    { transform: data => data.data },
)

const invitations = ref([])
const cancellingId = ref(null)
const submitting = ref(false)

const loadInvitations = async () => {
    try {
        const res = await fetch(`/api/memberships/issuers/${issuerUuid}/invitations`)
        if (res.ok)
            invitations.value = await res.json()
    } catch {
        // ignore
    }
}

const createDialogOpen = ref(false)
const memberToDelete = ref(null)
const deleteDialogOpen = computed({
    get: () => Boolean(memberToDelete.value),
    set: (v) => { if (!v) memberToDelete.value = null },
})
const roleLabel = (role) => ({ OWNER: 'Propietario', ADMIN: 'Administrador' }[role] || role)

const prevPage = () => setParam('page', params.value.page - 1)
const nextPage = () => setParam('page', params.value.page + 1)
watch(params, () => refresh())

const createNewMember = async (e) => {
    const form = e.target
    submitting.value = true
    try {
        const res = await fetch(`/api/memberships/issuers/${issuerUuid}/accounts`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                email: form.email.value,
                role: form.role.value,
            }),
        })
        const data = await res.json().catch(() => ({}))
        if (!res.ok)
            throw data

        form.reset()
        createDialogOpen.value = false

        if (data.pending) {
            toast.success({ title: 'Invitación enviada por correo electrónico' })
            await loadInvitations()
        } else {
            if (me.value?.account?.email === data?.member?.account?.email)
                await fetchMe(true)
            toast.success({ title: 'Miembro agregado' })
            await refresh()
            await loadInvitations()
        }
    } catch (err) {
        toast.error({ title: err?.message || 'Error al agregar miembro' })
    } finally {
        submitting.value = false
    }
}

const cancelInvitation = async (invite) => {
    cancellingId.value = invite.id
    try {
        const res = await fetch(`/api/memberships/issuers/${issuerUuid}/invitations/${invite.id}`, {
            method: 'DELETE',
        })
        if (!res.ok) throw await res.json().catch(() => ({}))
        toast.success({ title: 'Invitación cancelada' })
        await loadInvitations()
    } catch (err) {
        toast.error({ title: err?.message || 'No se pudo cancelar la invitación' })
    } finally {
        cancellingId.value = null
    }
}

const deleteMember = (member) => deleteApiMembershipsIssuersIssuerUuidAccountsAccountUuid(member.issuer.id, member.account.id)
    .then(({ data, status }) => status < 200 || status >= 300 ? Promise.reject(data) : Promise.resolve())
    .then(_ => me.value?.account?.email == member.account.email ? fetchMe(true) : Promise.resolve())
    .then(_ => refresh())
    .then(_ => { memberToDelete.value = null; toast.success({ title: 'Miembro eliminado' }) })
    .catch(data => toast.error({ title: data?.message || 'Error al eliminar miembro' }))

onMounted(loadInvitations)
</script>

<template>
    <div class="flex flex-col gap-6">
        <div class="card overflow-hidden">
            <div class="card-pad pb-4 flex items-center justify-between gap-4">
                <div>
                    <h2 class="font-display text-lg font-semibold">Miembros</h2>
                    <p class="text-sm text-ink-soft">Personas con acceso a esta organización.</p>
                </div>
                <button class="btn btn-primary btn-sm shrink-0" @click="createDialogOpen = true">
                    <Icon name="material-symbols:person-add" class="text-lg" />
                    Nuevo miembro
                </button>
            </div>

            <div class="overflow-x-auto">
                <table class="table">
                    <thead>
                        <tr>
                            <th>#</th>
                            <th>Nombre</th>
                            <th>Correo</th>
                            <th>Rol</th>
                            <th class="text-right">Acciones</th>
                        </tr>
                    </thead>
                    <tbody>
                        <tr v-if="status !== 'success'">
                            <td colspan="5">
                                <div class="flex items-center justify-center gap-3 py-8">
                                    <span class="spinner"></span>
                                    <span class="text-sm text-ink-soft">Cargando miembros...</span>
                                </div>
                            </td>
                        </tr>
                        <tr v-else-if="!paginatedMembers?.data?.length">
                            <td colspan="5">
                                <div class="empty">
                                    <Icon name="material-symbols:group" class="text-3xl text-ink-soft" />
                                    <p class="text-sm text-ink-soft">Sin miembros todavía.</p>
                                </div>
                            </td>
                        </tr>
                        <tr v-else v-for="membership in paginatedMembers?.data" :key="membership.id">
                            <td>
                                <button class="link font-mono text-xs" @click="copy(membership.id, 'ID copiado')">{{ membership.id.slice(0, 8) }}...</button>
                            </td>
                            <td class="font-medium">{{ membership.account.fullName }}</td>
                            <td>
                                <button class="link text-sm" @click="copy(membership.account.email, 'Email copiado')">{{ membership.account.email }}</button>
                            </td>
                            <td>
                                <span class="badge" :class="membership.role === MemberRole.OWNER ? 'badge-gold' : 'badge-teal'">
                                    {{ roleLabel(membership.role) }}
                                </span>
                            </td>
                            <td class="text-right">
                                <button class="btn btn-outline btn-sm text-danger" :aria-label="`Eliminar a ${membership.account.fullName}`"
                                    @click="memberToDelete = membership">
                                    <Icon name="material-symbols:delete" class="text-lg" />
                                </button>
                            </td>
                        </tr>
                    </tbody>
                </table>
            </div>
            <div class="border-t border-line p-4">
                <AppPagination :meta="paginatedMembers?.meta" @prev="prevPage" @next="nextPage" />
            </div>
        </div>

        <!-- Pending invitations -->
        <div v-if="invitations.length > 0" class="card overflow-hidden">
            <div class="card-pad pb-4">
                <h3 class="font-display text-base font-semibold">Invitaciones pendientes</h3>
                <p class="text-sm text-ink-soft">Se activarán automáticamente cuando la persona inicie sesión con Google.</p>
            </div>
            <div class="overflow-x-auto">
                <table class="table">
                    <thead>
                        <tr>
                            <th>Correo invitado</th>
                            <th>Rol</th>
                            <th class="hidden sm:table-cell">Expira</th>
                            <th class="text-right">Acciones</th>
                        </tr>
                    </thead>
                    <tbody>
                        <tr v-for="invite in invitations" :key="invite.id">
                            <td class="font-medium">{{ invite.email }}</td>
                            <td>
                                <span class="badge" :class="invite.role === MemberRole.OWNER ? 'badge-gold' : 'badge-teal'">
                                    {{ roleLabel(invite.role) }}
                                </span>
                            </td>
                            <td class="hidden sm:table-cell text-ink-soft tabular">{{ invite.expiresAt?.slice(0, 10) }}</td>
                            <td class="text-right">
                                <button type="button" class="btn btn-outline btn-sm text-danger"
                                    :disabled="cancellingId === invite.id" @click="cancelInvitation(invite)">
                                    Cancelar invitación
                                </button>
                            </td>
                        </tr>
                    </tbody>
                </table>
            </div>
        </div>
    </div>

    <!-- Create member dialog -->
    <AppModal v-model="createDialogOpen" title="Agregar o invitar miembro"
        subtitle="Si la persona aún no tiene cuenta, le enviaremos una invitación por correo electrónico.">
        <form @submit.prevent="createNewMember" class="flex flex-col gap-5">
            <div class="field">
                <label class="field-label" for="member-email">Correo electrónico</label>
                <input id="member-email" type="email" name="email" class="input" required />
            </div>
            <div class="field">
                <label class="field-label" for="member-role">Rol</label>
                <select id="member-role" name="role" class="select" required>
                    <option value="" disabled selected>Selecciona un rol</option>
                    <option :value="value" v-for="value in MemberRole" :key="value">{{ roleLabel(value) }}</option>
                </select>
            </div>
            <button class="btn btn-primary btn-block mt-2" :disabled="submitting">
                <span v-if="submitting" class="spinner"></span>
                <template v-else>Agregar o invitar</template>
            </button>
        </form>
    </AppModal>

    <!-- Delete member dialog -->
    <AppModal v-model="deleteDialogOpen" title="Eliminar miembro">
        <p class="text-sm text-ink-soft">
            ¿Confirmas la eliminación de <strong class="text-ink">{{ memberToDelete?.account?.fullName }}</strong>?
        </p>
        <div class="mt-6 flex gap-3 justify-end">
            <button type="button" class="btn btn-ghost" @click="memberToDelete = null">Cancelar</button>
            <button type="button" class="btn btn-danger" @click="deleteMember(memberToDelete)">Eliminar miembro</button>
        </div>
    </AppModal>
</template>
