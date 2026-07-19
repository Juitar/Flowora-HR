export function createAiSessionLoadGuard() {
  let revision = 0

  return {
    begin: () => revision,
    invalidate: () => { revision += 1 },
    isCurrent: (token: number) => token === revision,
  }
}
