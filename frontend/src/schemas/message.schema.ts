import { z } from 'zod'

export const messageSchema = z.object({
    subject: z.string(),
    body: z.string(),
    recipient: z.string().nullable(),
    // Why the email cannot be sent, if so
    unavailableReason: z.string().nullable(),
})

export type Message = z.infer<typeof messageSchema>
