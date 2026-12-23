import type { MeResponse } from "~/models"
import { getApiAuthMe, type getApiAuthMeResponse } from "~/services/authentication-resource/authentication-resource"

let currentFlight: Promise<MeResponse | null> | null = null

export const useAuth = () => {
    const meResponse = useState<getApiAuthMeResponse | null>('auth-response', () => null)
    const me = useState<MeResponse | null>('auth-user', () => null)
    const lastCheck = useState<number>('lastAuthCheck', () => 0)

    const CHECK_INTERVAL = 30 * 60 * 1000

    const fetchMe = async (force = false) => {
        const now = Date.now()

        if (!force && me.value && (now - lastCheck.value < CHECK_INTERVAL))
            return me.value

        if (!force && currentFlight)
            return currentFlight

        const request = (async () => {
            try {
                const payload = await getApiAuthMe()
                meResponse.value = payload

                if (payload.status === 200) {
                    me.value = payload.data
                    lastCheck.value = Date.now()
                    return payload.data
                }
                me.value = null
                lastCheck.value = 0
                return null
            } catch (e) {
                me.value = null
                lastCheck.value = 0
                meResponse.value = { data: null, status: 302 } as any
                return null
            } finally {
                if (currentFlight === request)
                    currentFlight = null
            }
        })()

        currentFlight = request
        return request
    }

    return { me, meResponse, fetchMe }
}
