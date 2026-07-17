export function createRequestGate() {
  let current = 0
  return {
    next: () => ++current,
    isCurrent: (request: number) => request === current,
  }
}
