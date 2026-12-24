export default defineNuxtRouteMiddleware(async (to, from) => {
    const { fetchMe, meResponse } = useAuth();
    const publicRouteNames = [
        'index',
        'login',
        'terms',
        'privacy',
        'badges-badgeId',
        'organizations-id',
        'u-accountUuid',
        'claim-code'
    ]

    const isPublicRoute = publicRouteNames.includes(to.name as string)
    await fetchMe()
    if (!isPublicRoute) {
        const status = meResponse.value?.status
        if (!status || (status >= 300 && status <= 399) || status === 401)
            return navigateTo(`/login?r=${encodeURIComponent(to.fullPath)}`)
        if (status === 404 && to.path !== '/register' && to.path !== '/logout')
            return navigateTo('/register')
    }
});
