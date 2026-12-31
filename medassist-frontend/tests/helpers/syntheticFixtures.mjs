/**
 * Shared synthetic test data builders for frontend unit tests.
 * Uses strictly synthetic identifiers and RFC 2606 @example.com emails.
 */
export function buildSyntheticUser(overrides = {}) {
  return {
    id: "synthetic-user-001",
    firstName: "Alex",
    lastName: "Synthetic",
    email: "synthetic.patient@example.com",
    roles: ["ROLE_USER"],
    active: true,
    ...overrides,
  };
}

export function buildSyntheticTrendPoint(overrides = {}) {
  return {
    id: "synthetic-trend-001",
    metric: "weight_kg",
    currentValue: 72.5,
    recordedAt: "2026-06-01T08:00:00.000Z",
    source: "MANUAL",
    ...overrides,
  };
}

export function buildSyntheticReport(overrides = {}) {
  return {
    id: "synthetic-report-001",
    fileName: "synthetic-cbc-panel.pdf",
    reportType: "LAB_REPORT",
    reportDate: "2026-06-01",
    labValues: [
      { name: "Weight", value: 72.5, unit: "kg" },
      { name: "Height", value: 175, unit: "cm" },
    ],
    ...overrides,
  };
}
