export default function (text: string, message: string) {
    const toast = useToast()
    if (!navigator?.clipboard) {
        toast.error({ title: 'No se pudo copiar al portapapeles' })
        return
    }
    navigator.clipboard.writeText(text)
        .then(() => toast.success({ title: message }))
        .catch(() => toast.error({ title: 'No se pudo copiar al portapapeles' }))
}
