import { defineConfig, devices } from '@playwright/test'

const PORT = 4173

export default defineConfig({
    testDir: './e2e',
    fullyParallel: true,
    forbidOnly: Boolean(process.env.CI),
    reporter: 'list',
    use: {
        ...devices['Desktop Chrome'],
        channel: 'chrome',
        baseURL: `http://localhost:${PORT}`,
        trace: 'retain-on-failure',
    },
    webServer: {
        command: `npm run preview -- --port ${PORT} --strictPort`,
        url: `http://localhost:${PORT}`,
        reuseExistingServer: false,
    },
})
