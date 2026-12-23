<script setup lang="ts">
const props = withDefaults(defineProps<{
    modelValue: boolean
    title: string
    subtitle?: string
    size?: 'sm' | 'md' | 'lg'
}>(), {
    size: 'md',
})

const emit = defineEmits<{
    (e: 'update:modelValue', value: boolean): void
}>()

const dialogRef = ref<HTMLDialogElement | null>(null)
const titleId = useId()

const sizeClass = computed(() => ({
    sm: 'max-w-sm',
    md: 'max-w-md',
    lg: 'max-w-lg',
}[props.size]))

const close = () => emit('update:modelValue', false)

watch(() => props.modelValue, async (isOpen) => {
    await nextTick()
    const el = dialogRef.value
    if (!el) return
    if (isOpen && !el.open) {
        el.showModal()
    } else if (!isOpen && el.open) {
        el.close()
    }
}, { immediate: true })

onBeforeUnmount(() => {
    if (dialogRef.value?.open)
        dialogRef.value.close()
})
</script>

<template>
    <dialog
        ref="dialogRef"
        :aria-labelledby="titleId"
        :class="[
            'fixed inset-0 z-50 m-auto w-[calc(100%-2rem)] rounded-2xl border border-line bg-surface p-0 text-ink shadow-card-hover backdrop:bg-black/55 backdrop:backdrop-blur-[2px]',
            sizeClass,
        ]"
        @cancel.prevent="close"
    >
        <div class="p-6">
            <div class="flex items-start justify-between gap-4 mb-4">
                <div class="min-w-0">
                    <h3 :id="titleId" class="font-display text-lg font-semibold text-ink">{{ title }}</h3>
                    <p v-if="subtitle" class="mt-1 text-sm text-ink-soft">{{ subtitle }}</p>
                </div>
                <button type="button" class="btn btn-ghost btn-icon shrink-0" aria-label="Cerrar" @click="close">
                    <Icon name="material-symbols:close" class="text-xl" />
                </button>
            </div>
            <slot />
        </div>
    </dialog>
</template>
