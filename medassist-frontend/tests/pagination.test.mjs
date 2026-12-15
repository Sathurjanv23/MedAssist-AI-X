import test from "node:test";
import assert from "node:assert/strict";

function paginate(records, page, size) {
  const from = page * size;
  return records.slice(from, from + size);
}

for (const total of [0, 1, 9, 10, 11, 20, 21, 22, 50]) {
  test(`pagination with ${total} records and size 10 omits or duplicates nothing`, () => {
    const all = Array.from({ length: total }, (_, i) => i + 1);
    const collected = [];
    let page = 0;
    while (true) {
      const slice = paginate(all, page, 10);
      collected.push(...slice);
      if (slice.length < 10) break;
      page += 1;
    }
    assert.deepEqual(collected, all);
  });
}
