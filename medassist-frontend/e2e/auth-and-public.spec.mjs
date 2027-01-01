import { test, expect } from "@playwright/test";

const SYNTHETIC_EMAIL = "e2e.synthetic.patient@example.com";

test.describe("Public & Auth Route Smoke Flows (Synthetic Data Only)", () => {
  test("landing page renders MedAssist AI X branding", async ({ page }) => {
    await page.goto("/");
    await expect(page).toHaveTitle(/MedAssist/i);
  });

  test("login page renders email/password form and accepts synthetic input", async ({ page }) => {
    await page.goto("/login");
    const emailInput = page.locator('input[type="email"]');
    const passwordInput = page.locator('input[type="password"]');
    await expect(emailInput).toBeVisible();
    await expect(passwordInput).toBeVisible();
    await emailInput.fill(SYNTHETIC_EMAIL);
    await expect(emailInput).toHaveValue(SYNTHETIC_EMAIL);
  });

  test("unauthenticated access to /dashboard redirects to /login", async ({ page }) => {
    await page.goto("/dashboard");
    await expect(page).toHaveURL(/\/login/);
  });
});
