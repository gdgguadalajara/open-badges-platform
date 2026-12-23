<script setup>
import json from '~/assets/json/json-dl-assertion-example.json'
const { me } = useAuth()

const formattedJson = computed(() => JSON.stringify(json, null, 2))
</script>

<template>
    <div class="flex flex-col gap-20 md:gap-28">
        <!-- Hero (asymmetric split, product moment on right) -->
        <section class="grid grid-cols-1 lg:grid-cols-12 gap-10 lg:gap-12 items-center pt-4 md:pt-8">
            <div class="lg:col-span-6 flex flex-col items-start gap-6">
                <span class="badge badge-gold">
                    <Icon name="material-symbols:verified" class="text-base" />
                    Compatible con Open Badges 2.0
                </span>

                <h1 class="font-display text-4xl font-semibold tracking-tight text-ink sm:text-5xl lg:text-[3.5rem] leading-[1.08] text-balance">
                    Insignias digitales verificables para tu comunidad
                </h1>

                <p class="max-w-xl text-base md:text-lg text-ink-soft leading-relaxed">
                    Entrega y comparte insignias digitales oficiales para eventos, talleres y comunidades,
                    listas para descargar o agregar directamente a LinkedIn.
                </p>

                <div class="flex flex-wrap items-center gap-3 pt-2">
                    <NuxtLink v-if="!me" to="/login" class="btn btn-primary btn-lg">
                        Iniciar sesión
                    </NuxtLink>
                    <NuxtLink v-else to="/profile" class="btn btn-primary btn-lg">
                        Ir a mi perfil
                    </NuxtLink>
                    <a href="#features" class="btn btn-outline btn-lg">
                        Cómo funciona
                    </a>
                </div>
            </div>

            <!-- Product moment: verifiable JSON-LD assertion preview -->
            <div class="lg:col-span-6">
                <div class="card overflow-hidden">
                    <div class="flex items-center justify-between gap-4 border-b border-line bg-surface-2 px-5 py-3.5">
                        <div class="flex items-center gap-2.5 min-w-0">
                            <AppLogo :size="24" />
                            <span class="font-mono text-xs text-ink-soft truncate">assertion.jsonld</span>
                        </div>
                        <span class="badge badge-teal shrink-0">Verificable en línea</span>
                    </div>
                    <pre class="overflow-x-auto bg-[#071223] p-5 font-mono text-xs leading-relaxed text-[#bae6fd] max-h-[380px]"><code>{{ formattedJson }}</code></pre>
                    <div class="flex flex-wrap items-center justify-between gap-2 border-t border-line bg-surface-2 px-5 py-3 text-xs text-ink-soft">
                        <span>Correo del destinatario protegido</span>
                        <span class="font-mono tabular">application/ld+json</span>
                    </div>
                </div>
            </div>
        </section>

        <!-- Capabilities -->
        <section id="features" class="flex flex-col gap-8">
            <div class="max-w-2xl">
                <h2 class="font-display text-2xl md:text-3xl font-semibold tracking-tight text-ink">
                    Diseñada para organizaciones que emiten reconocimiento real
                </h2>
                <p class="mt-2 text-base text-ink-soft">
                    Sin dependencias cerradas: cada credencial se verifica directamente en tu dominio y funciona en cualquier plataforma compatible.
                </p>
            </div>

            <div class="grid grid-cols-1 md:grid-cols-2 gap-6">
                <div class="card card-pad flex flex-col gap-3">
                    <div class="flex items-center gap-2.5 text-ink">
                        <Icon name="material-symbols:lock" class="text-xl text-teal shrink-0" />
                        <h3 class="font-display text-lg font-semibold">Imágenes con certificado incluido y privacidad</h3>
                    </div>
                    <p class="text-sm text-ink-soft leading-relaxed">
                        Cada imagen descargada (PNG o SVG) incluye sus datos de verificación sin exponer públicamente tu correo electrónico.
                    </p>
                </div>

                <div class="card card-pad flex flex-col gap-3">
                    <div class="flex items-center gap-2.5 text-ink">
                        <Icon name="material-symbols:language" class="text-xl text-teal shrink-0" />
                        <h3 class="font-display text-lg font-semibold">Portabilidad en cualquier plataforma</h3>
                    </div>
                    <p class="text-sm text-ink-soft leading-relaxed">
                        Quienes reciben una insignia pueden descargarla, compartir su perfil público o agregarla directamente a LinkedIn y otras plataformas compatibles.
                    </p>
                </div>

                <div class="card card-pad flex flex-col gap-3">
                    <div class="flex items-center gap-2.5 text-ink">
                        <Icon name="material-symbols:verified" class="text-xl text-teal shrink-0" />
                        <h3 class="font-display text-lg font-semibold">Verificación pública y revocación</h3>
                    </div>
                    <p class="text-sm text-ink-soft leading-relaxed">
                        Cualquier persona o institución puede confirmar al instante que una insignia es auténtica y sigue vigente.
                    </p>
                </div>

                <div class="card card-pad flex flex-col gap-3">
                    <div class="flex items-center gap-2.5 text-ink">
                        <Icon name="material-symbols:domain" class="text-xl text-teal shrink-0" />
                        <h3 class="font-display text-lg font-semibold">Gestión multi-organización</h3>
                    </div>
                    <p class="text-sm text-ink-soft leading-relaxed">
                        Cada comunidad administra su propio equipo, diseña sus insignias, las envía por correo o mediante código QR y consulta sus estadísticas.
                    </p>
                </div>
            </div>
        </section>
    </div>
</template>
