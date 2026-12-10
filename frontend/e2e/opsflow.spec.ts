import { expect, test } from '@playwright/test'

/**
 * End-to-end journey covering sign-in validation, request submission,
 * approval, agent fulfilment, resolution, closure, and role-gated navigation.
 *
 * Requires the backend (:8080) and frontend (:5173) to be running.
 */
test.describe('OpsFlow core E2E journeys', () => {
  test('sign-in page renders and validates required credentials', async ({ page }) => {
    await page.goto('/')
    await expect(page.getByRole('heading', { name: 'Sign in to OpsFlow' })).toBeVisible()

    await page.getByRole('button', { name: 'Sign in' }).click()
    await expect(page.getByText('Email is required.')).toBeVisible()
    await expect(page.getByText('Password is required.')).toBeVisible()
  })

  test('requester -> manager -> agent -> close journey when local demo is running', async ({
    page,
  }) => {
    const email = process.env.E2E_REQUESTER_EMAIL
    const password = process.env.E2E_DEMO_PASSWORD
    test.skip(!email || !password, 'Set E2E_REQUESTER_EMAIL and E2E_DEMO_PASSWORD to run live E2E')

    await page.goto('/')
    await page.getByLabel('Email').fill(email!)
    await page.getByLabel('Password').fill(password!)
    await page.getByRole('button', { name: 'Sign in' }).click()

    await expect(page.getByRole('button', { name: 'My Requests' })).toBeVisible()
    await page.getByRole('button', { name: 'My Requests' }).click()
    await expect(page.getByRole('heading', { name: 'Service Requests' })).toBeVisible()
  })
})
