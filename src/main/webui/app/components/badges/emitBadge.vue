<script setup>
import { postApiV2IssuersIssuerUuidBadgesBadgeClassUuidAssertions } from '~/services/issuer-assertion-resource/issuer-assertion-resource'

const { issuerId, badgeId } = defineProps(['issuerId', 'badgeId'])
const emit = defineEmits(['emitted'])

const toast = useToast()
const isLoading = ref(false)
const dialogOpen = ref(false)

const emailInput = ref('')
const evidenceUrl = ref('')
const entries = ref([]) // { email: string, valid: boolean }
const duplicateCount = ref(0)
const csvFileInput = ref(null)
const csvError = ref(null)
const importedFileName = ref(null)

const MAX_CSV_BYTES = 1024 * 1024 // 1 MB
const STRICT_EMAIL_RE = /^[a-z0-9](?:[a-z0-9._%+-]{0,62}[a-z0-9])?@(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)+[a-z]{2,63}$/
const HEADER_TOKENS = new Set(['email', 'emails', 'correo', 'correos', 'e-mail', 'mail', 'correo electronico', 'correo electrónico'])

const isValidEmail = (email) => {
    if (!email || email.length > 254 || email.includes('..'))
        return false
    return STRICT_EMAIL_RE.test(email)
}

const sanitizeToken = (raw) => {
    if (!raw) return ''
    return raw
        .replace(/^\uFEFF/, '')
        .replace(/[\u0000-\u001F\u007F]/g, '')
        .replace(/^["'\s]+|["'\s]+$/g, '')
        .trim()
        .toLowerCase()
}

const validEntries = computed(() => entries.value.filter(e => e.valid))
const invalidEntries = computed(() => entries.value.filter(e => !e.valid))

const addRawTokens = (rawList, { skipHeader = false } = {}) => {
    const existing = new Set(entries.value.map(e => e.email))
    let added = 0
    let duplicates = 0

    for (let i = 0; i < rawList.length; i++) {
        const cleaned = sanitizeToken(rawList[i])
        if (!cleaned) continue
        if (skipHeader && i === 0 && HEADER_TOKENS.has(cleaned)) continue
        if (existing.has(cleaned)) {
            duplicates++
            continue
        }
        existing.add(cleaned)
        entries.value.push({ email: cleaned, valid: isValidEmail(cleaned) })
        added++
    }

    duplicateCount.value += duplicates
    return { added, duplicates }
}

const commitInput = () => {
    if (!emailInput.value.trim()) return
    const tokens = emailInput.value.split(/[\s,;]+/)
    addRawTokens(tokens)
    emailInput.value = ''
}

const onKeydown = (e) => {
    if (['Enter', ',', ';', 'Tab'].includes(e.key)) {
        if (emailInput.value.trim()) {
            e.preventDefault()
            commitInput()
        }
    }
}

const onPaste = (e) => {
    const pasted = e.clipboardData?.getData('text') || ''
    if (/[\n,; \t]/.test(pasted)) {
        e.preventDefault()
        addRawTokens(pasted.split(/[\s,;]+/))
    }
}

const onCsvSelected = (event) => {
    csvError.value = null
    const file = event.target.files?.[0]
    if (!file) return

    if (file.size > MAX_CSV_BYTES) {
        csvError.value = 'El archivo CSV supera el límite de 1 MB.'
        resetFileInput()
        return
    }

    const reader = new FileReader()
    reader.onload = (e) => {
        const content = typeof e.target?.result === 'string' ? e.target.result : ''
        // Split lines and cells safely (handles quoted CSV values)
        const lines = content.replace(/^\uFEFF/, '').split(/\r?\n/)
        const rawTokens = []

        for (let lineIdx = 0; lineIdx < lines.length; lineIdx++) {
            const line = lines[lineIdx].trim()
            if (!line) continue
            const cells = line.split(/[,;\t]/).map(c => sanitizeToken(c)).filter(Boolean)
            if (lineIdx === 0 && cells.length > 0 && cells.every(c => HEADER_TOKENS.has(c) || !c.includes('@'))) {
                // Skip header row (e.g. "nombre,email" or "correo")
                if (cells.some(c => HEADER_TOKENS.has(c))) continue
            }
            for (const cell of cells) {
                rawTokens.push(cell)
            }
        }

        if (!rawTokens.length) {
            csvError.value = 'No se encontraron correos en el archivo seleccionado.'
            resetFileInput()
            return
        }

        addRawTokens(rawTokens, { skipHeader: true })
        importedFileName.value = file.name
        resetFileInput()
    }
    reader.onerror = () => {
        csvError.value = 'No se pudo leer el archivo. Verifica que sea un CSV de texto plano.'
        resetFileInput()
    }
    reader.readAsText(file, 'UTF-8')
}

const resetFileInput = () => {
    if (csvFileInput.value) csvFileInput.value.value = ''
}

const removeEntry = (email) => {
    entries.value = entries.value.filter(e => e.email !== email)
}

const removeAllInvalid = () => {
    entries.value = entries.value.filter(e => e.valid)
}

const clearAll = () => {
    entries.value = []
    duplicateCount.value = 0
    importedFileName.value = null
    csvError.value = null
    emailInput.value = ''
}

const openDialog = () => {
    csvError.value = null
    dialogOpen.value = true
}

const emitBadgesSubmit = async () => {
    if (isLoading.value) return
    commitInput()

    if (invalidEntries.value.length > 0) {
        toast.error({ title: `Corrige o elimina los ${invalidEntries.value.length} correos inválidos antes de emitir` })
        return
    }
    if (!validEntries.value.length) {
        toast.error({ title: 'Agrega al menos un correo electrónico válido' })
        return
    }

    isLoading.value = true
    try {
        const res = await postApiV2IssuersIssuerUuidBadgesBadgeClassUuidAssertions(issuerId, badgeId, {
            emails: validEntries.value.map(e => e.email),
            evidenceUrl: evidenceUrl.value.trim() || undefined,
        })
        if (res.status < 200 || res.status >= 300)
            throw res.data
        const count = validEntries.value.length
        clearAll()
        evidenceUrl.value = ''
        dialogOpen.value = false
        toast.success({ title: count === 1 ? 'Insignia emitida correctamente' : `${count} insignias emitidas correctamente` })
        emit('emitted')
    } catch (err) {
        toast.error({ title: err?.message || 'Error al emitir las insignias' })
    } finally {
        isLoading.value = false
    }
}
</script>

<template>
    <button class="btn btn-gold" @click="openDialog">
        <Icon name="material-symbols:add-task" class="text-lg" />
        Emitir insignia
    </button>

    <AppModal v-model="dialogOpen" title="Emitir insignias" size="lg"
        subtitle="Escribe, pega una lista o importa un archivo CSV con correos electrónicos.">
        <form @submit.prevent="emitBadgesSubmit" class="flex flex-col gap-5">
            <!-- Input + CSV button -->
            <div class="field">
                <div class="flex items-center justify-between gap-2">
                    <label class="field-label" for="emit-email-input">Destinatarios *</label>
                    <label class="btn btn-outline btn-sm cursor-pointer">
                        <Icon name="material-symbols:upload-file" class="text-base" />
                        Importar CSV
                        <input ref="csvFileInput" type="file" class="hidden" accept=".csv,.txt,text/csv,text/plain" @change="onCsvSelected" />
                    </label>
                </div>

                <div class="flex gap-2">
                    <input
                        id="emit-email-input"
                        v-model="emailInput"
                        type="text"
                        class="input flex-1"
                        placeholder="correo@ejemplo.com (Enter, coma o pega varios)"
                        autocomplete="off"
                        @keydown="onKeydown"
                        @paste="onPaste"
                        @blur="commitInput"
                    />
                    <button type="button" class="btn btn-outline shrink-0" @click="commitInput" :disabled="!emailInput.trim()">
                        Agregar
                    </button>
                </div>

                <p class="text-xs text-ink-soft">
                    Puedes pegar una columna desde Excel/Sheets o subir un CSV de correos (procesado localmente en tu navegador).
                </p>
                <p v-if="csvError" class="text-xs font-semibold text-danger">{{ csvError }}</p>
            </div>

            <!-- Summary + chips -->
            <div v-if="entries.length > 0" class="rounded-xl border border-line bg-surface-2 p-3.5 flex flex-col gap-3">
                <div class="flex flex-wrap items-center justify-between gap-2 text-xs">
                    <div class="flex flex-wrap items-center gap-2">
                        <span class="badge badge-success">{{ validEntries.length }} válidos</span>
                        <span v-if="invalidEntries.length" class="badge badge-danger">{{ invalidEntries.length }} inválidos</span>
                        <span v-if="duplicateCount" class="text-ink-soft">{{ duplicateCount }} duplicados omitidos</span>
                        <span v-if="importedFileName" class="font-mono text-ink-soft">{{ importedFileName }}</span>
                    </div>
                    <div class="flex items-center gap-2">
                        <button v-if="invalidEntries.length" type="button" class="cursor-pointer text-xs font-semibold text-danger hover:underline" @click="removeAllInvalid">
                            Quitar inválidos
                        </button>
                        <button type="button" class="cursor-pointer text-xs text-ink-soft hover:text-ink" @click="clearAll">
                            Limpiar todo
                        </button>
                    </div>
                </div>

                <div class="flex flex-wrap gap-1.5 max-h-40 overflow-y-auto pr-1">
                    <span
                        v-for="entry in entries"
                        :key="entry.email"
                        :class="[
                            'inline-flex items-center gap-1.5 rounded-lg border px-2.5 py-1 text-xs font-mono',
                            entry.valid
                                ? 'border-line-strong bg-surface text-ink'
                                : 'border-danger/40 bg-danger/10 text-danger'
                        ]"
                    >
                        <Icon v-if="!entry.valid" name="material-symbols:error-outline" class="text-sm shrink-0" />
                        <span class="truncate max-w-[220px]">{{ entry.email }}</span>
                        <button type="button" class="cursor-pointer hover:opacity-70" :aria-label="`Quitar ${entry.email}`" @click="removeEntry(entry.email)">
                            <Icon name="material-symbols:close" class="text-sm" />
                        </button>
                    </span>
                </div>
            </div>

            <!-- Evidence URL -->
            <div class="field">
                <label class="field-label" for="evidence">URL de evidencia (opcional)</label>
                <input id="evidence" v-model="evidenceUrl" type="url" name="evidence" class="input" placeholder="https://..." />
            </div>

            <!-- Actions -->
            <div class="flex justify-end gap-3 pt-1">
                <button type="button" class="btn btn-ghost" @click="dialogOpen = false">Cancelar</button>
                <button class="btn btn-primary" :disabled="isLoading || !validEntries.length || invalidEntries.length > 0">
                    <span v-if="isLoading" class="spinner"></span>
                    <template v-else>
                        {{ validEntries.length === 1 ? 'Emitir 1 insignia' : validEntries.length > 1 ? `Emitir a ${validEntries.length} correos` : 'Emitir insignias' }}
                    </template>
                </button>
            </div>
        </form>
    </AppModal>
</template>
