/** @param {number} lbs @returns {number} */
export function lbsToKg(lbs) {
  return Math.round(lbs * 0.45359237 * 10) / 10;
}

/** @param {number} kg @returns {number} */
export function kgToLbs(kg) {
  return Math.round(kg * 2.20462262 * 10) / 10;
}

/** @param {number} inches @returns {number} */
export function inchesToCm(inches) {
  return Math.round(inches * 2.54 * 10) / 10;
}

/** @param {number} cm @returns {number} */
export function cmToInches(cm) {
  return Math.round((cm / 2.54) * 10) / 10;
}
