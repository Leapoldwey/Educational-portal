import { createApiClient } from '@/shared/api/client'
import { apiConfig } from '@/shared/api/config'

export const authClient = createApiClient(apiConfig.auth)
authClient.defaults.withCredentials = true

export const tutorClient = createApiClient(apiConfig.tutor)

export const studentClient = createApiClient(apiConfig.student)

export const scheduleClient = createApiClient(apiConfig.schedule)

export const chatClient = createApiClient(apiConfig.chat)

export const reviewClient = createApiClient(apiConfig.review)

export const materialClient = createApiClient(apiConfig.material)

export const supportClient = createApiClient(apiConfig.support)

export const logsClient = createApiClient(apiConfig.logs)
