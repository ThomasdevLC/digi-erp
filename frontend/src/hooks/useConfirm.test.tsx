import { act, fireEvent, render, screen } from '@testing-library/react'
import { expect, test, vi } from 'vitest'
import { useConfirm } from './useConfirm'

function Page({ onAnswer }: { onAnswer: (question: string, confirmed: boolean) => void }) {
    const { confirm, dialog } = useConfirm()
    const ask = async (message: string) => onAnswer(message, await confirm({ message }))

    return (
        <>
            <button onClick={() => void ask('first')}>Ask first</button>
            <button onClick={() => void ask('second')}>Ask second</button>
            {dialog}
        </>
    )
}

test.each([
    ['Continuer', true],
    ['Revenir', false],
])(
    'a question asked before the "close" event of the previous one is shown (%s)',
    async (button, confirmed) => {
        // Browsers hide the dialog at once but send "close" later, unlike the stub of the setup
        const closed: HTMLDialogElement[] = []
        vi.spyOn(HTMLDialogElement.prototype, 'close').mockImplementation(function (
            this: HTMLDialogElement,
            returnValue = '',
        ) {
            this.open = false
            this.returnValue = returnValue
            closed.push(this)
        })
        const sendClose = () =>
            act(async () =>
                closed.splice(0).forEach((dialog) => fireEvent(dialog, new Event('close'))),
            )
        const onAnswer = vi.fn()
        render(<Page onAnswer={onAnswer} />)

        fireEvent.click(screen.getByText('Ask first'))
        fireEvent.click(screen.getByRole('button', { name: button }))
        fireEvent.click(screen.getByText('Ask second'))
        expect(screen.getByRole('dialog')).toHaveAccessibleDescription('second')

        await sendClose()
        expect(onAnswer.mock.calls).toEqual([['first', confirmed]])
        expect(screen.getByRole('dialog')).toHaveAccessibleDescription('second')

        fireEvent.click(screen.getByRole('button', { name: 'Continuer' }))
        await sendClose()
        expect(onAnswer.mock.calls).toEqual([
            ['first', confirmed],
            ['second', true],
        ])
        expect(screen.queryByRole('dialog', { hidden: true })).not.toBeInTheDocument()
    },
)
