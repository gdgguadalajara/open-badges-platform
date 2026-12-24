<script setup>
const props = defineProps({
    mode: {
        type: String,
        default: 'badge', // 'badge' | 'logo' | 'avatar'
        validator: (v) => ['badge', 'logo', 'avatar'].includes(v)
    },
    initialUrl: {
        type: String,
        default: null
    }
})

const emit = defineEmits(['update:image', 'remove'])
const previewUrl = ref(props.initialUrl)
const error = ref(null)
const fileInput = ref(null)

watch(() => props.initialUrl, (val) => {
    if (!fileInput.value?.files?.length)
        previewUrl.value = val
})

const isLogo = computed(() => props.mode === 'logo')
const isAvatar = computed(() => props.mode === 'avatar')

const acceptAttr = computed(() => {
    if (isAvatar.value) return 'image/png, image/jpeg'
    if (isLogo.value) return 'image/png, image/jpeg, image/svg+xml'
    return 'image/png, image/svg+xml'
})

const helperTitle = computed(() => {
    if (isAvatar.value) return 'Foto cuadrada (PNG o JPG)'
    if (isLogo.value) return 'Logo (PNG, JPG o SVG)'
    return 'Insignia cuadrada (PNG o SVG)'
})

const helperSubtitle = computed(() => {
    if (isAvatar.value) return 'Proporción cuadrada 1:1 · Máx. 2 MB'
    if (isLogo.value) return '128×128 a 1024×1024 px · Máx. 2 MB'
    return '256×256 a 1024×1024 px (1:1) · Máx. 2 MB'
})

const MAX_RASTER_BYTES = 2 * 1024 * 1024
const MAX_SVG_BYTES = 512 * 1024
const MIN_DIMENSION = computed(() => (isLogo.value || isAvatar.value ? 128 : 256))
const MAX_DIMENSION = 1024
const MAX_LOGO_RATIO = 3

const detectFormatFromHeader = async (file) => {
    const buffer = await file.slice(0, 512).arrayBuffer()
    const bytes = new Uint8Array(buffer)
    if (
        bytes.length >= 8 &&
        bytes[0] === 0x89 && bytes[1] === 0x50 && bytes[2] === 0x4e && bytes[3] === 0x47 &&
        bytes[4] === 0x0d && bytes[5] === 0x0a && bytes[6] === 0x1a && bytes[7] === 0x0a
    ) {
        return 'png'
    }
    if (bytes.length >= 3 && bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff) {
        return 'jpeg'
    }
    const text = new TextDecoder('utf-8').decode(bytes).replace(/^\uFEFF/, '').trim().toLowerCase()
    if (text.startsWith('<svg') || (text.startsWith('<?xml') && text.includes('<svg'))) {
        return 'svg'
    }
    return null
}

const onFileChange = async (event) => {
    error.value = null
    const file = event.target.files?.[0]
    if (!file) return

    const format = await detectFormatFromHeader(file)
    const unsupported =
        !format ||
        (isAvatar.value && format === 'svg') ||
        (!isLogo.value && !isAvatar.value && format === 'jpeg')

    if (unsupported) {
        if (isAvatar.value)
            error.value = 'Formato no soportado. La foto de perfil debe ser PNG o JPG.'
        else if (isLogo.value)
            error.value = 'Formato no soportado. Sube una imagen PNG, JPG o SVG.'
        else
            error.value = 'Formato no soportado. Las insignias deben ser PNG o SVG.'
        resetInput(false)
        return
    }

    const maxBytes = format === 'svg' ? MAX_SVG_BYTES : MAX_RASTER_BYTES
    if (file.size > maxBytes) {
        error.value = format === 'svg'
            ? 'El archivo SVG es demasiado pesado (máximo 512 KB).'
            : 'La imagen es demasiado pesada (máximo 2 MB).'
        resetInput(false)
        return
    }

    const reader = new FileReader()
    reader.onload = (e) => {
        const dataUrl = e.target?.result
        const img = new Image()
        img.src = dataUrl
        img.onerror = () => {
            error.value = 'No se pudo leer la imagen. Verifica que el archivo no esté dañado.'
            resetInput(false)
        }
        img.onload = () => {
            const w = img.naturalWidth || img.width
            const h = img.naturalHeight || img.height
            if (format !== 'svg' && !isAvatar.value) {
                if (w < MIN_DIMENSION.value || h < MIN_DIMENSION.value) {
                    error.value = `Resolución muy baja (${w}×${h} px). Usa al menos ${MIN_DIMENSION.value}×${MIN_DIMENSION.value} px.`
                    resetInput(false)
                    return
                }
                if (w > MAX_DIMENSION || h > MAX_DIMENSION) {
                    error.value = `Imagen demasiado grande (${w}×${h} px). Máximo ${MAX_DIMENSION}×${MAX_DIMENSION} px.`
                    resetInput(false)
                    return
                }
            }
            if ((isAvatar.value || !isLogo.value) && w !== h) {
                error.value = isAvatar.value
                    ? `La foto de perfil debe ser cuadrada 1:1 (actual: ${w}×${h} px).`
                    : `La insignia debe ser cuadrada 1:1 (actual: ${w}×${h} px).`
                resetInput(false)
                return
            }
            if (isLogo.value && w > 0 && h > 0 && Math.max(w, h) / Math.min(w, h) > MAX_LOGO_RATIO) {
                error.value = 'La proporción del logotipo es demasiado alargada (máximo 3:1).'
                resetInput(false)
                return
            }
            previewUrl.value = dataUrl
            emit('update:image', dataUrl)
        }
    }
    reader.readAsDataURL(file)
}

const resetInput = (notifyRemove = true) => {
    previewUrl.value = null
    emit('update:image', null)
    if (notifyRemove) emit('remove')
    if (fileInput.value) fileInput.value.value = ''
}
</script>

<template>
    <div :class="['flex gap-3', isAvatar ? 'flex-col sm:flex-row items-center' : 'flex-col items-center']">
        <label
            :class="[
                'group relative flex cursor-pointer flex-col items-center justify-center overflow-hidden border-2 border-dashed border-line-strong bg-surface-2 transition-colors hover:border-teal shrink-0',
                isAvatar ? 'h-24 w-24 rounded-2xl' : isLogo ? 'h-44 w-full max-w-xs rounded-2xl' : 'aspect-square w-64 rounded-[2rem]'
            ]">
            <img v-if="previewUrl" :src="previewUrl"
                :class="['absolute inset-0 h-full w-full', isLogo ? 'object-contain p-3' : 'object-cover']"
                :alt="isAvatar ? 'Foto de perfil' : isLogo ? 'Vista previa del logotipo' : 'Vista previa de la insignia'" />
            <div v-else-if="isAvatar" class="flex flex-col items-center justify-center p-2 text-center">
                <Icon name="material-symbols:add-a-photo-outline" class="text-2xl text-ink-soft group-hover:text-teal transition-colors" />
            </div>
            <div v-else class="flex flex-col items-center justify-center p-6 text-center">
                <span class="mb-3 flex h-14 w-14 items-center justify-center rounded-2xl bg-teal-soft text-teal">
                    <Icon name="material-symbols:image" class="text-2xl" />
                </span>
                <p class="text-sm font-medium text-ink">{{ helperTitle }}</p>
                <p class="mt-1 text-xs text-ink-soft">{{ helperSubtitle }}</p>
            </div>
            <input ref="fileInput" type="file" class="hidden" :accept="acceptAttr" @change="onFileChange" />
        </label>

        <div v-if="isAvatar" class="flex flex-col items-center sm:items-start gap-1 text-center sm:text-left">
            <p class="text-sm font-medium text-ink">{{ helperTitle }}</p>
            <p class="text-xs text-ink-soft">{{ helperSubtitle }}</p>
            <button v-if="previewUrl" type="button" class="btn btn-ghost btn-sm mt-1 !px-2 text-danger" @click="resetInput(true)">
                Quitar foto
            </button>
            <p v-if="error" class="text-xs font-semibold text-danger mt-1">{{ error }}</p>
        </div>

        <template v-else>
            <button v-if="previewUrl" type="button" class="btn btn-ghost btn-sm" @click="resetInput(true)">
                Quitar imagen
            </button>
            <p v-if="error" class="text-center text-xs font-semibold text-danger">{{ error }}</p>
        </template>
    </div>
</template>
