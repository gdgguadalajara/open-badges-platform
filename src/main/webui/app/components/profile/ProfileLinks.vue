<script setup lang="ts">
const props = defineProps<{
    websiteUrl?: string | null
    githubUrl?: string | null
    gitlabUrl?: string | null
    linkedinUrl?: string | null
    stackoverflowUrl?: string | null
    xUrl?: string | null
}>()

const formatLabel = (rawUrl: string, kind: string) => {
    try {
        const u = new URL(rawUrl)
        const path = u.pathname.replace(/^\/+|\/+$/g, '')
        if (kind === 'website') {
            const host = u.hostname.replace(/^www\./, '')
            return path ? `${host}/${path}` : host
        }
        if (kind === 'linkedin') {
            return path.replace(/^(in|company)\//, '') || 'LinkedIn'
        }
        if (kind === 'stackoverflow') {
            const parts = path.split('/').filter(Boolean)
            return parts.length >= 3 ? parts[2] : parts[parts.length - 1] || 'Stack Overflow'
        }
        return path || u.hostname.replace(/^www\./, '')
    } catch {
        return rawUrl
    }
}

const links = computed(() => {
    const list: Array<{ kind: string; url: string; label: string; title: string }> = []
    if (props.websiteUrl) list.push({ kind: 'website', url: props.websiteUrl, label: formatLabel(props.websiteUrl, 'website'), title: 'Sitio web' })
    if (props.githubUrl) list.push({ kind: 'github', url: props.githubUrl, label: formatLabel(props.githubUrl, 'github'), title: 'GitHub' })
    if (props.gitlabUrl) list.push({ kind: 'gitlab', url: props.gitlabUrl, label: formatLabel(props.gitlabUrl, 'gitlab'), title: 'GitLab' })
    if (props.linkedinUrl) list.push({ kind: 'linkedin', url: props.linkedinUrl, label: formatLabel(props.linkedinUrl, 'linkedin'), title: 'LinkedIn' })
    if (props.stackoverflowUrl) list.push({ kind: 'stackoverflow', url: props.stackoverflowUrl, label: formatLabel(props.stackoverflowUrl, 'stackoverflow'), title: 'Stack Overflow' })
    if (props.xUrl) list.push({ kind: 'x', url: props.xUrl, label: formatLabel(props.xUrl, 'x'), title: 'X' })
    return list
})
</script>

<template>
    <div v-if="links.length" class="border-t border-line pt-4 flex flex-col gap-2.5">
        <span class="text-xs font-medium text-ink-soft">Enlaces</span>
        <ul class="flex flex-col gap-2">
            <li v-for="item in links" :key="item.kind">
                <a :href="item.url" target="_blank" rel="noopener noreferrer" :title="item.title"
                    class="flex items-center gap-2.5 text-sm text-ink-soft hover:text-ink transition-colors min-w-0">
                    <!-- Website -->
                    <Icon v-if="item.kind === 'website'" name="material-symbols:language" class="text-[18px] shrink-0" />

                    <!-- GitHub -->
                    <svg v-else-if="item.kind === 'github'" class="h-[18px] w-[18px] shrink-0" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                        <path d="M12 2C6.477 2 2 6.484 2 12.017c0 4.425 2.865 8.18 6.839 9.504.5.092.682-.217.682-.483 0-.237-.008-.868-.013-1.703-2.782.605-3.369-1.343-3.369-1.343-.454-1.158-1.11-1.466-1.11-1.466-.908-.62.069-.608.069-.608 1.003.07 1.53 1.032 1.53 1.032.892 1.53 2.341 1.088 2.91.832.092-.647.35-1.088.636-1.338-2.22-.253-4.555-1.113-4.555-4.951 0-1.093.39-1.988 1.029-2.688-.103-.253-.446-1.272.098-2.65 0 0 .84-.27 2.75 1.026A9.564 9.564 0 0 1 12 6.844a9.59 9.59 0 0 1 2.504.337c1.909-1.296 2.747-1.027 2.747-1.027.546 1.379.202 2.398.1 2.651.64.7 1.028 1.595 1.028 2.688 0 3.848-2.339 4.695-4.566 4.943.359.309.678.92.678 1.855 0 1.338-.012 2.419-.012 2.747 0 .268.18.58.688.482A10.02 10.02 0 0 0 22 12.017C22 6.484 17.522 2 12 2Z" />
                    </svg>

                    <!-- GitLab -->
                    <svg v-else-if="item.kind === 'gitlab'" class="h-[18px] w-[18px] shrink-0" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                        <path d="M22.65 14.39 12 22.13 1.35 14.39a.84.84 0 0 1-.3-.94l1.22-3.78 2.44-7.51a.42.42 0 0 1 .82 0l2.44 7.51h8.06l2.44-7.51a.42.42 0 0 1 .82 0l2.44 7.51 1.22 3.78a.84.84 0 0 1-.3.94Z" />
                    </svg>

                    <!-- LinkedIn -->
                    <svg v-else-if="item.kind === 'linkedin'" class="h-[18px] w-[18px] shrink-0" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                        <path d="M19 3a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h14m-.5 15.5v-5.3a3.26 3.26 0 0 0-3.26-3.26c-.85 0-1.84.52-2.28 1.3v-1.11h-2.79v8.37h2.79v-4.93c0-.77.62-1.4 1.39-1.4a1.4 1.4 0 0 1 1.4 1.4v4.93h2.75M6.88 8.56a1.68 1.68 0 0 0 1.68-1.68c0-.93-.75-1.69-1.68-1.69a1.69 1.69 0 0 0-1.69 1.69c0 .93.76 1.68 1.69 1.68m1.39 9.94v-8.37H5.5v8.37h2.77Z" />
                    </svg>

                    <!-- Stack Overflow -->
                    <svg v-else-if="item.kind === 'stackoverflow'" class="h-[18px] w-[18px] shrink-0" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                        <path d="M17.36 20.2v-5.38h1.79V22H3v-7.18h1.8v5.38h12.56ZM6.77 14.32l.37-1.76 8.79 1.85-.37 1.76-8.79-1.85Zm1.16-4.21.76-1.61 8.14 3.78-.76 1.62-8.14-3.79Zm2.26-3.99 1.15-1.38 6.9 5.76-1.15 1.37-6.9-5.75Zm4.45-4.25L20 9.08l-1.44 1.07-5.36-7.21 1.44-1.07ZM6.59 18.41v-1.8h8.98v1.8H6.59Z" />
                    </svg>

                    <!-- X -->
                    <svg v-else-if="item.kind === 'x'" class="h-[18px] w-[18px] shrink-0" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                        <path d="M18.244 2.25h3.308l-7.227 8.26 8.502 11.24H16.17l-5.214-6.817L4.99 21.75H1.68l7.73-8.835L1.254 2.25H8.08l4.713 6.231zm-1.161 17.52h1.833L7.084 4.126H5.117z" />
                    </svg>

                    <span class="truncate">{{ item.label }}</span>
                </a>
            </li>
        </ul>
    </div>
</template>
