export interface ItemsToReplenish {
    title: string
    items: string[]
}

// The API only gives the text of the message: titles end with ":", items start with "- "
export function parseReplenishment(body: string): ItemsToReplenish[] {
    const groups: ItemsToReplenish[] = []
    for (const line of body.split('\n')) {
        if (line.startsWith('- ')) groups.at(-1)?.items.push(line.slice(2))
        else if (line.endsWith(' :')) groups.push({ title: line.slice(0, -2), items: [] })
    }
    return groups
}
