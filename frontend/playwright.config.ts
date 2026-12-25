import { defineConfig, devices } from '@playwright/test'

// Runs against the real stack started by "./check.sh e2e"
export default defineConfig({
    testDir: './e2e',
    fullyParallel: true,
    forbidOnly: Boolean(process.env.CI),
    reporter: 'list',
    use: {
        ...devices['Desktop Chrome'],
        channel: 'chrome',
        baseURL: process.env.E2E_BASE_URL,
        trace: 'retain-on-failure',
    },
})
