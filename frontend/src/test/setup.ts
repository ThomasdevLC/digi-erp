import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterEach } from 'vitest'

// jsdom knows the element but not its methods
HTMLDialogElement.prototype.showModal = function () {
    this.open = true
}
HTMLDialogElement.prototype.close = function (returnValue = '') {
    if (!this.open) return
    this.open = false
    this.returnValue = returnValue
    this.dispatchEvent(new Event('close'))
}

Element.prototype.scrollIntoView = () => {}

afterEach(() => {
    cleanup()
    sessionStorage.clear()
})
