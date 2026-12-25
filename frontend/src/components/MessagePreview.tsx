import type { Message } from '@/schemas/message.schema'

export const MessagePreview = ({ message }: { message: Message }) => (
    <figure aria-label="Aperçu du message">
        <figcaption>{message.subject}</figcaption>
        <pre>{message.body}</pre>
    </figure>
)
